#!/usr/bin/env bash
set -euo pipefail

# Inicia o MouseBridgeDaemon (UID shell, sem root) no aparelho Android via ADB.
# Usa setsid + redirecionamento completo para sobreviver ao encerramento do adb shell
# e à desconexão do cabo USB (até reiniciar o aparelho).

LOG_REMOTE="/data/local/tmp/touchpad-bridge.log"

echo "Localizando APK com.touchpadcursor no aparelho..."
APK_PATH="$(adb shell pm path com.touchpadcursor | head -n 1 | tr -d '\r' | cut -d: -f2)"
if [[ -z "${APK_PATH}" ]]; then
    echo "ERRO: com.touchpadcursor não está instalado no aparelho." >&2
    echo "Instale primeiro com: adb install -r -g dist/touchpad-cursor-latest.apk" >&2
    exit 1
fi

echo "Encerrando instância anterior (se houver)..."
adb shell 'pkill -f "[M]ouseBridgeDaemon" 2>/dev/null || true'
sleep 0.3

echo "Iniciando MouseBridgeDaemon V5 com setsid (${APK_PATH})..."
adb shell "setsid app_process -Djava.class.path='${APK_PATH}' / com.touchpadcursor.MouseBridgeDaemon </dev/null >${LOG_REMOTE} 2>&1 &"
sleep 1.2

echo "--- Log do daemon (${LOG_REMOTE}) ---"
adb shell "cat ${LOG_REMOTE} 2>/dev/null || true"
echo "-------------------------------------"

if adb shell "ps -ef | grep -v grep | grep -q MouseBridgeDaemon"; then
    echo "OK! MouseBridgeDaemon V5 está rodando em segundo plano (127.0.0.1:41973, autenticado)."
    echo "Abra Touchpad Cursor -> Ajustes (ou toque em 'Reconectar') para confirmar o cartão verde."
else
    echo "ERRO: o daemon encerrou imediatamente! Verifique o log acima." >&2
    exit 1
fi
