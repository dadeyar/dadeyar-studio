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
!pip install -q fastapi uvicorn python-multipart diffusers transformers accelerate imageio[ffmpeg]
!wget -q https://github.com/cloudflare/cloudflared/releases/latest/download/cloudflared-linux-amd64 -O /usr/local/bin/cloudflared && chmod +x /usr/local/bin/cloudflared

import torch, uuid, threading, subprocess, time, base64, uvicorn
from fastapi import FastAPI, BackgroundTasks
from pydantic import BaseModel
from diffusers import LTXPipeline, LTXImageToVideoPipeline
from diffusers.utils import export_to_video, load_image

pipe_t2v = LTXPipeline.from_pretrained("Lightricks/LTX-Video-0.9.5", torch_dtype=torch.bfloat16).to("cuda")
app = FastAPI()
jobs = {}

class VideoReq(BaseModel):
    prompt: str
    width: int = 512
    height: int = 704
    duration_sec: int = 5
    image_b64: str | None = None

def run_job(jid, req):
    try:
        num_frames = min(121, max(25, req.duration_sec * 16 + 1))
        frames = pipe_t2v(prompt=req.prompt, width=req.width, height=req.height, num_frames=num_frames, num_inference_steps=20).frames[0]
        out_path = f"/tmp/{jid}.mp4"
        export_to_video(frames, out_path, fps=16)
        jobs[jid] = {"status": "done", "path": out_path}
    except Exception as e:
        jobs[jid] = {"status": "error", "error": str(e)}

@app.get("/health")
def health(): return {"ok": True, "gpu": torch.cuda.get_device_name(0)}

@app.post("/generate_video")
def gen(req: VideoReq, bg: BackgroundTasks):
    jid = str(uuid.uuid4())[:8]
    jobs[jid] = {"status": "running"}
    bg.add_task(run_job, jid, req)
    return {"job_id": jid, "status": "running"}

@app.get("/status/{jid}")
def status(jid: str): return jobs.get(jid, {"status": "not_found"})

from fastapi.responses import FileResponse
@app.get("/download/{jid}")
def dl(jid: str): return FileResponse(jobs[jid]["path"], media_type="video/mp4")

threading.Thread(target=lambda: uvicorn.run(app, host="0.0.0.0", port=7860), daemon=True).start()
proc = subprocess.Popen(["cloudflared", "tunnel", "--url", "http://127.0.0.1:7860"], stderr=subprocess.PIPE, text=True)
for line in proc.stderr:
    if "trycloudflare.com" in line:
        print("✅ COPY THIS LINK INTO DADEYAR STUDIO:", line.strip())
    """.trimIndent()
}
