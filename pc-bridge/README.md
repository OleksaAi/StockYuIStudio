# StockYuI Studio — PC Wi-Fi Bridge

This optional local server lets the Android app send a full-resolution image to your Windows/Linux PC for AI background removal using BiRefNet. The processed PNG is returned to the app.

## Windows setup

1. Install Python 3.10 or 3.11 (64-bit).
2. Open this folder in File Explorer.
3. Open Command Prompt in this folder.
4. Create an environment and install dependencies:

```bat
py -3.11 -m venv .venv
.venv\Scripts\activate
python -m pip install --upgrade pip
pip install -r requirements.txt
```

5. Start the bridge with a private token (replace the sample with your own long random value):

```bat
python bridge.py --host 0.0.0.0 --port 8765 --token "CHANGE-THIS-TO-A-LONG-RANDOM-SECRET"
```

The first start downloads the BiRefNet model and may take time. Keep the terminal window open.

## Connect Android

- Connect the phone and PC to the same trusted Wi-Fi network.
- Find the PC's IPv4 address with `ipconfig` (Windows) or `ip addr` (Linux).
- In StockYuI Studio → GIMP, set the bridge URL to `http://PC-IP:8765`.
- Paste the same token into **Ключ доступу до ПК**.
- Press **ПК Wi-Fi**.

Check the connection from the phone's browser by opening `http://PC-IP:8765/health`.

## Security

- The bridge is intended for a private LAN only. Do not expose port 8765 to the internet or configure router port forwarding.
- The token protects the processing endpoint. Anyone with the token and LAN access can submit images for processing.
- The app sends the image directly to the PC; the server does not save uploaded files.
- The PC firewall may ask permission for Python on private networks. Allow private-network access only.
- Use a trusted Wi-Fi network. The Debug Android build permits HTTP for this private-LAN bridge. Release builds disable cleartext traffic; configure HTTPS/TLS before connecting a Release build to the bridge.

## Notes

- Model: `birefnet-general` (CPU inference). First use downloads model weights.
- Output: transparent PNG, or white-background PNG when selected in the app.
- This bridge performs background removal; it does not remotely control the desktop GIMP application.
