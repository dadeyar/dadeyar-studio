package com.dadeyar.studio.engine

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.File

/**
 * Offline helper for the Dadeyar Free GPU (Colab / Kaggle) Server notebook:
 * 1) Exports the bundled `Dadeyar_Free_GPU_Video_Server.ipynb` from APK assets directly into
 *    Downloads (`DadeyarStudio/`) & opens the Android Share sheet so users in Iran don't hit GitHub 404.
 * 2) Provides a clean 1-cell Python script users can paste straight into `colab.new` or `kaggle.com/code`.
 */
object ColabNotebookHelper {

    private const val ASSET_NAME = "Dadeyar_Free_GPU_Video_Server.ipynb"

    fun exportNotebookAndShare(context: Context): Result<File> = runCatching {
        val cacheOut = File(context.cacheDir, ASSET_NAME)
        context.assets.open(ASSET_NAME).use { inp ->
            cacheOut.outputStream().use { out -> inp.copyTo(out) }
        }

        // Also save a clean copy to public Downloads/DadeyarStudio if Android Q+ MediaStore succeeds
        runCatching {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, ASSET_NAME)
                put(MediaStore.Downloads.MIME_TYPE, "application/x-ipynb+json")
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/DadeyarStudio")
            }
            val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            if (uri != null) {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    cacheOut.inputStream().use { inp -> inp.copyTo(out) }
                }
            }
        }

        val shareUri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", cacheOut)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/octet-stream"
            putExtra(Intent.EXTRA_STREAM, shareUri)
            putExtra(Intent.EXTRA_SUBJECT, "Dadeyar Free GPU Video Server Notebook (.ipynb)")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "ذخیره یا ارسال نوت‌بوک به گوگل درایو / Colab").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
        cacheOut
    }

    fun getOneCellColabScript(): String = """
# === Dadeyar Studio Free T4 GPU Video Server (Colab / Kaggle 1-Cell) ===
!pip install -q fastapi uvicorn python-multipart diffusers transformers accelerate imageio[ffmpeg] pillow edge-tts
!wget -q https://github.com/cloudflare/cloudflared/releases/latest/download/cloudflared-linux-amd64 -O /usr/local/bin/cloudflared && chmod +x /usr/local/bin/cloudflared

import base64, io, os, subprocess, threading, time, uuid
import torch
from PIL import Image
from fastapi import FastAPI, File, Form, HTTPException, UploadFile
from fastapi.responses import FileResponse
from pydantic import BaseModel
from diffusers import LTXPipeline, LTXImageToVideoPipeline
from diffusers.utils import export_to_video

dtype = torch.bfloat16 if (torch.cuda.is_available() and torch.cuda.is_bf16_supported()) else torch.float16
print("Loading Lightricks/LTX-Video with CPU offload for free T4 GPU...")
pipe_t2v = LTXPipeline.from_pretrained("Lightricks/LTX-Video", torch_dtype=dtype)
pipe_t2v.enable_model_cpu_offload()
pipe_t2v.vae.enable_tiling()
pipe_i2v = None

app = FastAPI(title="Dadeyar Free GPU Video Server")
jobs = {}
os.makedirs("/tmp/dadeyar_videos", exist_ok=True)

class VideoReq(BaseModel):
    prompt: str
    width: int = 512
    height: int = 768
    duration_sec: float = 5.0
    image_base64: str = ""
    image_b64: str = ""

def run_job(jid: str, req: VideoReq):
    global pipe_i2v
    try:
        jobs[jid]["status"] = "running"
        num_frames = max(25, min(121, int(req.duration_sec * 16) // 8 * 8 + 1))
        w = max(256, min(768, (req.width // 32) * 32))
        h = max(256, min(768, (req.height // 32) * 32))
        raw_b64 = (req.image_base64 or req.image_b64 or "").strip()
        if raw_b64:
            if "," in raw_b64:
                raw_b64 = raw_b64.split(",", 1)[1]
            if pipe_i2v is None:
                pipe_i2v = LTXImageToVideoPipeline.from_pipe(pipe_t2v)
            init_img = Image.open(io.BytesIO(base64.b64decode(raw_b64))).convert("RGB").resize((w, h))
            frames = pipe_i2v(
                image=init_img,
                prompt=req.prompt,
                negative_prompt="blurry, distorted face, text watermark, low quality",
                width=w,
                height=h,
                num_frames=num_frames,
                num_inference_steps=28,
            ).frames[0]
        else:
            frames = pipe_t2v(
                prompt=req.prompt,
                negative_prompt="blurry, distorted face, text watermark, low quality",
                width=w,
                height=h,
                num_frames=num_frames,
                num_inference_steps=28,
            ).frames[0]
        out_path = f"/tmp/dadeyar_videos/{jid}.mp4"
        export_to_video(frames, out_path, fps=16)
        jobs[jid] = {"status": "completed", "path": out_path}
    except Exception as e:
        jobs[jid] = {"status": "failed", "error": str(e)}

@app.get("/health")
def health():
    return {"ok": True, "gpu": torch.cuda.get_device_name(0) if torch.cuda.is_available() else "cpu"}

@app.post("/generate_video")
def gen(req: VideoReq):
    jid = str(uuid.uuid4())[:12]
    jobs[jid] = {"status": "queued"}
    threading.Thread(target=run_job, args=(jid, req), daemon=True).start()
    return {"job_id": jid, "status": "queued"}

@app.get("/status/{jid}")
def status(jid: str):
    if jid not in jobs:
        raise HTTPException(404, "job not found")
    return {"job_id": jid, "status": jobs[jid].get("status", "unknown"), "error": jobs[jid].get("error", "")}

@app.get("/download/{jid}")
def dl(jid: str):
    item = jobs.get(jid)
    if not item or item.get("status") not in ("completed", "done"):
        raise HTTPException(404, "video not ready")
    return FileResponse(item["path"], media_type="video/mp4", filename=f"{jid}.mp4")

def ensure_seedvc_repo():
    if not os.path.isdir("/tmp/seed-vc/.git"):
        subprocess.run(["git", "clone", "--depth", "1", "https://github.com/Plachta/seed-vc.git", "/tmp/seed-vc"], check=True)
        req_f = "/tmp/seed-vc/requirements.txt"
        if os.path.isfile(req_f):
            subprocess.run(["pip", "install", "-q", "-r", req_f], check=False)

@app.post("/api/voice-convert")
async def voice_convert(
    source_audio: UploadFile = File(...),
    target_audio: UploadFile = File(...),
    singing_mode: str = Form("true"),
    auto_f0_adjust: str = Form("true"),
    pitch_shift: int = Form(0),
):
    ensure_seedvc_repo()
    wid = str(uuid.uuid4())[:8]
    wdir = f"/tmp/dadeyar_vc_{wid}"
    os.makedirs(wdir, exist_ok=True)
    src_p, ref_p, out_dir = f"{wdir}/src.wav", f"{wdir}/ref.wav", f"{wdir}/out"
    os.makedirs(out_dir, exist_ok=True)
    with open(src_p, "wb") as f:
        f.write(await source_audio.read())
    with open(ref_p, "wb") as f:
        f.write(await target_audio.read())
    cmd = [
        "python3", "/tmp/seed-vc/inference.py",
        "--source", src_p, "--target", ref_p, "--output", out_dir,
        "--diffusion-steps", "18",
        "--f0-condition", "True" if singing_mode.lower() == "true" else "False",
        "--auto-f0-adjust", "True" if auto_f0_adjust.lower() == "true" else "False",
        "--semi-tone-shift", str(int(pitch_shift)),
        "--fp16", "True",
    ]
    res = subprocess.run(cmd, cwd="/tmp/seed-vc", capture_output=True, text=True)
    wavs = [os.path.join(out_dir, fn) for fn in os.listdir(out_dir) if fn.endswith(".wav")] if os.path.isdir(out_dir) else []
    if res.returncode != 0 or not wavs:
        raise HTTPException(500, (res.stderr or res.stdout or "Seed-VC failed")[-250:])
    return FileResponse(wavs[0], media_type="audio/wav", filename=f"vc_{wid}.wav")

@app.post("/api/voice-clone")
async def voice_clone(
    ref_audio: UploadFile = File(...),
    text: str = Form(...),
    speed: float = Form(1.0),
):
    import re
    ensure_seedvc_repo()
    wid = str(uuid.uuid4())[:8]
    wdir = f"/tmp/dadeyar_vclone_{wid}"
    os.makedirs(wdir, exist_ok=True)
    ref_p, base_mp3, base_wav, out_dir = f"{wdir}/ref.wav", f"{wdir}/base.mp3", f"{wdir}/base.wav", f"{wdir}/out"
    os.makedirs(out_dir, exist_ok=True)
    with open(ref_p, "wb") as f:
        f.write(await ref_audio.read())
    is_fa = bool(re.search(r"[\u0600-\u06FF]", text))
    voice = "fa-IR-DilaraNeural" if is_fa else "en-US-AriaNeural"
    pct = int(round((float(speed) - 1.0) * 100))
    rate_arg = f"+{pct}%" if pct >= 0 else f"{pct}%"
    subprocess.run(["edge-tts", "--voice", voice, "--rate", rate_arg, "--text", text.strip(), "--write-media", base_mp3], check=True)
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", base_mp3, "-ac", "1", "-ar", "44100", base_wav], check=True)
    cmd = [
        "python3", "/tmp/seed-vc/inference.py",
        "--source", base_wav, "--target", ref_p, "--output", out_dir,
        "--diffusion-steps", "16", "--f0-condition", "False", "--auto-f0-adjust", "False", "--fp16", "True",
    ]
    res = subprocess.run(cmd, cwd="/tmp/seed-vc", capture_output=True, text=True)
    wavs = [os.path.join(out_dir, fn) for fn in os.listdir(out_dir) if fn.endswith(".wav")] if os.path.isdir(out_dir) else []
    if res.returncode != 0 or not wavs:
        raise HTTPException(500, (res.stderr or res.stdout or "Voice clone failed")[-250:])
    return FileResponse(wavs[0], media_type="audio/wav", filename=f"clone_{wid}.wav")

threading.Thread(target=lambda: uvicorn.run(app, host="0.0.0.0", port=7860, log_level="warning"), daemon=True).start()
time.sleep(2)
proc = subprocess.Popen(["cloudflared", "tunnel", "--url", "http://127.0.0.1:7860"], stderr=subprocess.PIPE, text=True)
for line in proc.stderr:
    if "trycloudflare.com" in line:
        print("✅ COPY THIS LINK INTO DADEYAR STUDIO:", line.strip())
        break
proc.wait()
    """.trimIndent()
}
