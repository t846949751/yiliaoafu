#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""医疗阿福 构建脚本：aapt2 + javac + d8 + zipalign + apksigner（复用 ~/workspace/android-build 工具链）。"""
import os
import shutil
import subprocess
import sys
import zipfile

APP_NAME = "医疗阿福"
HOME = os.path.expanduser("~")
ROOT = os.path.join(HOME, "workspace", "yiliaoafu-apk")
PROJ = os.path.join(ROOT, "project")
BUILD = os.path.join(PROJ, "build")
AB = os.path.join(HOME, "workspace", "android-build")
OUT_APK = os.path.join(ROOT, APP_NAME + ".apk")


def first_existing(candidates):
    for p in candidates:
        if p and os.path.exists(p):
            return p
    return None


def find_tools():
    java_home = first_existing([
        os.environ.get("JAVA_HOME"),
        os.path.join(AB, "jdk17"),
        os.path.join(AB, "jdk"),
    ])
    if not java_home:
        sys.exit("找不到 JDK（~/workspace/android-build/jdk17）")
    javac = os.path.join(java_home, "bin", "javac")
    java = os.path.join(java_home, "bin", "java")

    bt = None
    bt_root = os.path.join(AB, "sdk", "build-tools")
    if os.path.isdir(bt_root):
        for v in sorted(os.listdir(bt_root)):
            if os.path.exists(os.path.join(bt_root, v, "aapt2")):
                bt = os.path.join(bt_root, v)
                break
    if not bt:
        sys.exit("找不到 build-tools（~/workspace/android-build/sdk/build-tools）")

    aapt2 = os.path.join(bt, "aapt2")
    d8 = os.path.join(bt, "d8")
    zipalign = os.path.join(bt, "zipalign")
    apksigner = os.path.join(bt, "apksigner")
    lib_dir = os.path.join(bt, "lib")

    android_jar = first_existing([
        os.path.join(AB, "sdk", "platforms", "android-34", "android.jar"),
        os.path.join(AB, "sdk", "platforms", "android-35", "android.jar"),
    ])
    if not android_jar:
        sys.exit("找不到 android.jar（~/workspace/android-build/sdk/platforms/android-34）")
    for p in (aapt2, d8, zipalign, apksigner, javac, java, android_jar):
        if not os.path.exists(p):
            sys.exit("缺少工具：" + p)
    return {
        "java_home": java_home, "javac": javac, "java": java,
        "aapt2": aapt2, "d8": d8, "zipalign": zipalign, "apksigner": apksigner,
        "lib": lib_dir, "android_jar": android_jar,
    }


def run(cmd, cwd=None, env=None, check=True):
    print("$", " ".join(cmd))
    r = subprocess.run(cmd, cwd=cwd, env=env)
    if check and r.returncode != 0:
        sys.exit("命令失败（%d）：%s" % (r.returncode, " ".join(cmd)))
    return r.returncode


def find_keystore(t):
    ks = first_existing([
        os.environ.get("KEYSTORE"),
        os.path.join(AB, "debug.keystore"),
        os.path.join(AB, "app", "build", "debug.keystore"),
        os.path.join(AB, "sdk", "debug.keystore"),
    ])
    if ks:
        return ks
    # 在 android-build 里找名为 debug.keystore 的文件
    for root, dirs, files in os.walk(AB):
        if "debug.keystore" in files:
            return os.path.join(root, "debug.keystore")
    # 没有就生成一个标准 debug.keystore
    ks = os.path.join(AB, "debug.keystore")
    keytool = os.path.join(t["java_home"], "bin", "keytool")
    run([keytool, "-genkeypair", "-keystore", ks, "-storepass", "android",
         "-alias", "androiddebugkey", "-keypass", "android", "-keyalg", "RSA",
         "-keysize", "2048", "-validity", "10000", "-dname", "CN=Android Debug,O=Android,C=US"])
    return ks


def sign(t, env, aligned, out_apk, ks):
    """用 apksigner 签名；优先走 build-tools 的 apksigner 包装，不行就 java -jar lib/apksigner.jar。"""
    if os.path.exists(out_apk):
        os.remove(out_apk)
    args_tail = ["sign",
                 "--ks", ks, "--ks-pass", "pass:android",
                 "--key-pass", "pass:android",
                 "--ks-key-alias", "androiddebugkey",
                 "--v1-signing-enabled", "true",
                 "--v2-signing-enabled", "true",
                 "--out", out_apk, aligned]
    rc = run([t["apksigner"]] + args_tail, env=env, check=False)
    if rc != 0 or not os.path.exists(out_apk):
        apksigner_jar = os.path.join(t["lib"], "apksigner.jar")
        rc = run([t["java"], "-jar", apksigner_jar] + args_tail, env=env, check=False)
    return rc == 0 and os.path.exists(out_apk)


def gen_keystore(t, env, ks):
    keytool = os.path.join(t["java_home"], "bin", "keytool")
    if os.path.exists(ks):
        os.remove(ks)
    run([keytool, "-genkeypair", "-keystore", ks, "-storepass", "android",
         "-alias", "androiddebugkey", "-keypass", "android", "-keyalg", "RSA",
         "-keysize", "2048", "-validity", "10000",
         "-dname", "CN=Android Debug,O=Android,C=US"], env=env)


def main():
    t = find_tools()
    print("工具链:", t)
    if os.path.isdir(BUILD):
        shutil.rmtree(BUILD)
    gen = os.path.join(BUILD, "gen")
    classes = os.path.join(BUILD, "classes")
    dex_dir = os.path.join(BUILD, "dex")
    for d in (gen, classes, dex_dir):
        os.makedirs(d, exist_ok=True)

    env = dict(os.environ)
    env["JAVA_HOME"] = t["java_home"]
    env["PATH"] = os.path.join(t["java_home"], "bin") + os.pathsep + env.get("PATH", "")

    # 1) 资源编译
    res_zip = os.path.join(BUILD, "res.zip")
    run([t["aapt2"], "compile", "--dir", os.path.join(PROJ, "res"), "-o", res_zip], env=env)

    # 2) 资源链接 + 生成 R.java
    apk_unsigned = os.path.join(BUILD, "unsigned.apk")
    run([t["aapt2"], "link",
         "-I", t["android_jar"],
         "--manifest", os.path.join(PROJ, "AndroidManifest.xml"),
         "--java", gen,
         "--min-sdk-version", "26",
         "--target-sdk-version", "34",
         "--version-code", "1",
         "--version-name", "1.0",
         "-o", apk_unsigned,
         res_zip], env=env)

    # 3) 编译 Java
    sources = []
    for root, dirs, files in os.walk(os.path.join(PROJ, "src")):
        for f in files:
            if f.endswith(".java"):
                sources.append(os.path.join(root, f))
    for root, dirs, files in os.walk(gen):
        for f in files:
            if f.endswith(".java"):
                sources.append(os.path.join(root, f))
    sources.sort()
    print("Java 源文件 %d 个" % len(sources))
    run([t["javac"], "-encoding", "UTF-8", "-source", "8", "-target", "8",
         "-nowarn", "-Xlint:-options",
         "-classpath", t["android_jar"],
         "-d", classes] + sources, env=env)

    class_files = []
    for root, dirs, files in os.walk(classes):
        for f in files:
            if f.endswith(".class"):
                class_files.append(os.path.join(root, f))
    print("class 文件 %d 个" % len(class_files))

    # 4) d8 转 dex
    d8_cmd = [t["d8"], "--lib", t["android_jar"], "--min-api", "26",
              "--output", dex_dir] + class_files
    if run(d8_cmd, env=env, check=False) != 0:
        # 某些 d8 是 shell 包装；fallback: java -cp lib/d8.jar com.android.tools.r8.D8
        d8_jar = os.path.join(t["lib"], "d8.jar")
        run([t["java"], "-cp", d8_jar, "com.android.tools.r8.D8",
             "--lib", t["android_jar"], "--min-api", "26",
             "--output", dex_dir] + class_files, env=env)
    dex_files = [os.path.join(dex_dir, f) for f in os.listdir(dex_dir) if f.endswith(".dex")]
    if not dex_files:
        sys.exit("d8 没有生成 dex")
    print("dex:", dex_files)

    # 5) 把 classes.dex 打进 apk
    with_dex = os.path.join(BUILD, "with_dex.apk")
    with zipfile.ZipFile(apk_unsigned, "r") as zin:
        names = set(zin.namelist())
        with zipfile.ZipFile(with_dex, "w") as zout:
            for item in zin.infolist():
                data = zin.read(item.filename)
                if item.filename.startswith("META-INF/"):
                    continue
                zout.writestr(item, data)
            for dex in dex_files:
                arc = os.path.basename(dex)
                if arc in names:
                    continue
                zi = zipfile.ZipInfo(arc, date_time=(2026, 1, 1, 0, 0, 0))
                zi.compress_type = zipfile.ZIP_DEFLATED
                with open(dex, "rb") as f:
                    zout.writestr(zi, f.read())

    # 6) zipalign
    aligned = os.path.join(BUILD, "aligned.apk")
    run([t["zipalign"], "-f", "-p", "4", with_dex, aligned], env=env)

    # 7) 签名
    ks = find_keystore(t)
    print("keystore:", ks)
    signed = sign(t, env, aligned, OUT_APK, ks)
    if not signed:
        # 复用到的 keystore 密码/别名不匹配：换用工作区自己的标准 debug.keystore
        ks = os.path.join(ROOT, "debug.keystore")
        print("原 keystore 不可用，生成临时 debug keystore:", ks)
        gen_keystore(t, env, ks)
        signed = sign(t, env, aligned, OUT_APK, ks)
    if not signed or not os.path.exists(OUT_APK):
        sys.exit("签名失败，未生成 APK")

    # 8) 验证
    run([t["zipalign"], "-c", "-v", "4", OUT_APK], env=env, check=False)
    verify_jar = os.path.join(t["lib"], "apksigner.jar")
    rc = run([t["java"], "-jar", verify_jar, "verify", "--verbose", OUT_APK], env=env, check=False)
    info = subprocess.run([t["aapt2"], "dump", "badging", OUT_APK], env=env, capture_output=True, text=True)
    print(info.stdout)
    print("APK:", OUT_APK, "%.1f KB" % (os.path.getsize(OUT_APK) / 1024.0))
    if rc != 0:
        sys.exit("apksigner verify 失败")
    print("构建成功 ✅")


if __name__ == "__main__":
    main()
