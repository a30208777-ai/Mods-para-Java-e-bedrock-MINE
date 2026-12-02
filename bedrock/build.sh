#!/usr/bin/env bash
# Gera os arquivos .mcaddon / .mcpack em dist/bedrock
set -euo pipefail
cd "$(dirname "$0")"
python3 tools/gerar.py >/dev/null
OUT=../dist/bedrock
V=$(tr -d "[:space:]" < ../VERSAO)
rm -rf "$OUT" && mkdir -p "$OUT"
# Container: BP + RP juntos
(zip -qr "$OUT/OneMapasOfficialModsContainer-$V.mcaddon" OneMapasContainer_BP OneMapasContainer_RP)
for r in Lobisomem Vampiro Anao Fada Elfo Orc Deus; do
  (cd "${r}_BP" && zip -qr "../$OUT/OneMapas-${r}-$V.mcpack" .)
done
# Terror: BP + RP
(zip -qr "$OUT/OneMapas-Terror-$V.mcaddon" Terror_BP Terror_RP)
# Pacote completo (Container + todas as racas)
zip -qr "$OUT/OneMapas-TODOS-$V.mcaddon" OneMapasContainer_BP OneMapasContainer_RP *_BP Terror_RP -x 'tools/*'
ls -la "$OUT"
