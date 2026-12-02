#!/usr/bin/env python3
"""Sobe a versao de TODOS os pacotes One Mapas (Java e Bedrock) e gera os arquivos.

Uso:
  python3 versao.py patch     # 1.1.0 -> 1.1.1  (correcao de bug)
  python3 versao.py minor     # 1.1.0 -> 1.2.0  (raca/recurso novo)
  python3 versao.py major     # 1.1.0 -> 2.0.0  (mudanca grande / incompativel)
  python3 versao.py 1.4.2     # versao exata
  python3 versao.py --mostrar # so mostra a versao atual

A versao fica no arquivo VERSAO e e aplicada em:
  - java/**/pom.xml (todos os plugins: OneMapas-<Raca>-<versao>.jar)
  - plugin.yml (via ${project.version})
  - bedrock: manifest.json de todos os packs e as dependencias entre eles
Depois compila tudo e atualiza a pasta downloads/ (precisa de Java 25 + Maven).
"""
import glob, os, re, shutil, subprocess, sys

RAIZ = os.path.dirname(os.path.abspath(__file__))
ARQ = os.path.join(RAIZ, "VERSAO")


def ler():
    with open(ARQ, encoding="utf-8") as f:
        return f.read().strip()


def proxima(atual, tipo):
    ma, mi, pa = (int(x) for x in atual.split("."))
    if tipo == "major":
        return f"{ma + 1}.0.0"
    if tipo == "minor":
        return f"{ma}.{mi + 1}.0"
    if tipo == "patch":
        return f"{ma}.{mi}.{pa + 1}"
    if re.fullmatch(r"\d+\.\d+\.\d+", tipo):
        return tipo
    sys.exit("Use: patch | minor | major | X.Y.Z")


def aplicar_poms(antiga, nova):
    # troca so a versao do proprio projeto (br.onemapas) e a referencia ao parent
    padrao = re.compile(r"(<groupId>br\.onemapas</groupId>\s*<artifactId>[^<]+</artifactId>\s*<version>)" + re.escape(antiga) + "(</version>)")
    for pom in glob.glob(os.path.join(RAIZ, "java", "**", "pom.xml"), recursive=True):
        with open(pom, encoding="utf-8") as f:
            s = f.read()
        s2 = padrao.sub(lambda m: m.group(1) + nova + m.group(2), s)
        if s2 != s:
            with open(pom, "w", encoding="utf-8") as f:
                f.write(s2)


def compilar():
    env = dict(os.environ)
    jdk = "/usr/lib/jvm/java-21-openjdk-amd64"
    if os.path.isdir(jdk):
        env["JAVA_HOME"] = jdk
    shutil.rmtree(os.path.join(RAIZ, "java", "dist"), ignore_errors=True)
    subprocess.run(["mvn", "-q", "-B", "package"], cwd=os.path.join(RAIZ, "java"), env=env, check=True)
    subprocess.run([os.path.join(RAIZ, "bedrock", "build.sh")], check=True, stdout=subprocess.DEVNULL)
    dl = os.path.join(RAIZ, "downloads")
    shutil.rmtree(dl, ignore_errors=True)
    os.makedirs(os.path.join(dl, "java"))
    os.makedirs(os.path.join(dl, "bedrock"))
    for j in glob.glob(os.path.join(RAIZ, "java", "dist", "*.jar")):
        shutil.copy(j, os.path.join(dl, "java"))
    for b in glob.glob(os.path.join(RAIZ, "dist", "bedrock", "*")):
        shutil.copy(b, os.path.join(dl, "bedrock"))


def main():
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    atual = ler()
    if sys.argv[1] == "--mostrar":
        print(atual)
        return
    nova = proxima(atual, sys.argv[1])
    aplicar_poms(atual, nova)
    with open(ARQ, "w", encoding="utf-8") as f:
        f.write(nova + "\n")
    print(f"Versao: {atual} -> {nova}")
    compilar()
    print("Pacotes gerados em downloads/")


if __name__ == "__main__":
    main()
