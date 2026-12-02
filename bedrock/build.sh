#!/usr/bin/env bash
# Gera os arquivos .mcaddon / .mcpack em dist/bedrock
set -euo pipefail
cd "$(dirname "$0")"
python3 tools/gerar.py >/dev/null
OUT=../dist/bedrock
rm -rf "$OUT" && mkdir -p "$OUT"
# Container: BP + RP juntos
(zip -qr "$OUT/OneMapasOfficialModsContainer.mcaddon" OneMapasContainer_BP OneMapasContainer_RP)
for r in Lobisomem Vampiro Anao Fada Elfo Orc Deus; do
  (cd "${r}_BP" && zip -qr "../$OUT/OneMapas-${r}.mcpack" .)
done
# Pacote completo (Container + todas as racas)
zip -qr "$OUT/OneMapas-TODOS.mcaddon" OneMapasContainer_BP OneMapasContainer_RP *_BP -x 'tools/*'
ls -la "$OUT"
