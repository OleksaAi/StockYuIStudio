@echo off
setlocal
if not exist .venv\Scripts\python.exe (
  py -3.11 -m venv .venv
)
call .venv\Scripts\activate.bat
python -m pip install --upgrade pip
pip install -r requirements.txt
set /p STOCKYUI_TOKEN=Enter a long private bridge token:
python bridge.py --host 0.0.0.0 --port 8765 --token "%STOCKYUI_TOKEN%"
pause
