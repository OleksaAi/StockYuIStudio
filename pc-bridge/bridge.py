import argparse
import hmac
import io
import os
from typing import Optional

from fastapi import FastAPI, Header, HTTPException, Query, Request
from fastapi.responses import Response
from PIL import Image
from rembg import new_session, remove

app = FastAPI(title="StockYuI Studio PC Bridge", version="1.0.0")
ACCESS_TOKEN = os.environ.get("STOCKYUI_BRIDGE_TOKEN", "")
MODEL_NAME = os.environ.get("STOCKYUI_MODEL", "birefnet-general")
session = None
MAX_UPLOAD_BYTES = 50 * 1024 * 1024


@app.on_event("startup")
def load_model():
    global session
    if not ACCESS_TOKEN:
        raise RuntimeError("Set STOCKYUI_BRIDGE_TOKEN before starting the bridge.")
    session = new_session(MODEL_NAME)


@app.get("/health")
def health():
    return {"ok": True, "service": "StockYuI Studio PC Bridge", "model": MODEL_NAME}


@app.post("/remove-background")
async def remove_background(
    request: Request,
    white_background: bool = Query(default=True),
    x_bridge_token: Optional[str] = Header(default=None),
):
    if not x_bridge_token or not hmac.compare_digest(x_bridge_token, ACCESS_TOKEN):
        raise HTTPException(status_code=401, detail="Invalid bridge token.")

    raw = await request.body()
    if not raw or len(raw) > MAX_UPLOAD_BYTES:
        raise HTTPException(status_code=413, detail="Image is empty or larger than 50 MB.")

    try:
        result = remove(raw, session=session)
        image = Image.open(io.BytesIO(result)).convert("RGBA")
        if white_background:
            background = Image.new("RGBA", image.size, (255, 255, 255, 255))
            background.alpha_composite(image)
            image = background.convert("RGB")
        output = io.BytesIO()
        image.save(output, format="PNG", optimize=True)
        return Response(content=output.getvalue(), media_type="image/png")
    except Exception as exc:
        raise HTTPException(status_code=500, detail=f"Background removal failed: {exc}") from exc


def main():
    parser = argparse.ArgumentParser(description="StockYuI Studio local Wi-Fi image bridge")
    parser.add_argument("--host", default="0.0.0.0")
    parser.add_argument("--port", type=int, default=8765)
    parser.add_argument("--token", default=os.environ.get("STOCKYUI_BRIDGE_TOKEN", ""))
    parser.add_argument("--model", default=os.environ.get("STOCKYUI_MODEL", "birefnet-general"))
    args = parser.parse_args()

    if not args.token:
        parser.error("Provide --token or set STOCKYUI_BRIDGE_TOKEN.")

    global ACCESS_TOKEN, MODEL_NAME
    ACCESS_TOKEN = args.token
    MODEL_NAME = args.model
    os.environ["STOCKYUI_BRIDGE_TOKEN"] = args.token
    os.environ["STOCKYUI_MODEL"] = args.model

    import uvicorn
    print("StockYuI Studio PC Bridge")
    print(f"Model: {args.model}")
    print(f"Listening on: http://0.0.0.0:{args.port}")
    print("In the Android app, use your PC's LAN IPv4 address, port 8765.")
    print("Keep this server on a trusted private Wi-Fi network only.")
    uvicorn.run(app, host=args.host, port=args.port, log_level="info")


if __name__ == "__main__":
    main()
