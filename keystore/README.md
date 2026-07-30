# Keystore

## release.keystore

用于 release 构建签名的密钥库。**不提交 git**（已在 `.gitignore` 中忽略 `keystore/*.keystore`）。

## 生成新 keystore

```bash
keytool -genkeypair \
  -keystore release.keystore \
  -alias yunoseek-release \
  -keyalg RSA \
  -keysize 2048 \
  -validity 9125 \
  -storepass <password> \
  -keypass <password> \
  -dname "CN=YunoSeek, OU=Development, O=OwnBangDream, L=Shanghai, ST=Shanghai, C=CN"
```

## keystore.properties

构建时读取的凭据文件，**不提交 git**（已在 `.gitignore` 中忽略）：

```properties
storeFile=../keystore/release.keystore
storePassword=<password>
keyAlias=yunoseek-release
keyPassword=<password>
```

`app/build.gradle.kts` 会在构建时读取此文件并配置 `signingConfigs.release`。
