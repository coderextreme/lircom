#!/bin/zsh
python -m venv venv
source venv/Scripts/activate || source venv/bin/activate
pip install .
pip install fastapi
python3 translation_server.py &
source lirshort.sh
