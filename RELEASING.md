# リリース手順

公開先は Maven Central（Central Portal）。groupId は `xyz.stargazy`、artifactId は `feedpulse-picker` / `feedpulse-compose`。Maven Central に公開した版は削除できない。

1. 各モジュールの `build.gradle.kts` の `version` を更新し、`CHANGELOG.md` に新バージョンの節を追加する（2 モジュールの `version` は同じにする）。
2. `./gradlew build publishToMavenLocal` が通ることを確認し、PR で `main` に取り込む。
3. `main` で `git tag vX.Y.Z` を打って push する。
4. タグ `vX.Y.Z` の push で `.github/workflows/release.yml` が `publishAndReleaseToMavenCentral` を実行し、署名して Central Portal へアップロードし、検証通過後に自動で公開する（検証は含まない。手順2で済ませる）。タグ名とモジュールの `version` が一致しないと、ワークフローは公開前に失敗する。
5. 公開から数分〜数十分後に `https://central.sonatype.com/artifact/xyz.stargazy/feedpulse-picker` と `https://repo1.maven.org/maven2/xyz/stargazy/` に反映される（検索への反映はさらに遅れる）。

## 初回だけ必要な準備（メンテナ）

1. [Central Portal](https://central.sonatype.com/) のアカウントを作る。
2. Namespaces で `xyz.stargazy` を追加し、表示される検証キーを `stargazy.xyz` の DNS TXT レコード（ホストは `@`）に登録して Verify する。
3. GPG 鍵を作り、公開鍵を鍵サーバーへ登録する。

   ```sh
   gpg --full-generate-key                      # RSA 4096、有効期限は運用に合わせる
   gpg --keyserver keyserver.ubuntu.com --send-keys <KEY_ID>
   gpg --keyserver keys.openpgp.org --send-keys <KEY_ID>   # 任意（メール認証が別途要る）
   ```

4. Central Portal の Account → Generate User Token で、公開用ユーザートークン（username / password）を作る。
5. GitHub の `stargazy-xyz/feedpulse-android` → Settings → Secrets and variables → Actions に次を登録する。

   | Secret | 値 |
   | --- | --- |
   | `MAVEN_CENTRAL_USERNAME` | 手順4のトークンの username |
   | `MAVEN_CENTRAL_PASSWORD` | 手順4のトークンの password |
   | `SIGNING_IN_MEMORY_KEY` | `gpg --export-secret-keys --armor <KEY_ID> \| grep -v '^-----' \| grep -v '^=' \| tr -d '\n'`（先頭行と末尾を除き改行なし） |
   | `SIGNING_IN_MEMORY_KEY_PASSWORD` | 鍵のパスフレーズ（なければ空） |

   秘密鍵・トークンはリポジトリにコミットしない。`SIGNING_IN_MEMORY_KEY_ID` は不要（鍵が 1 つなら）。

## 利用側の設定

追加のリポジトリ設定は要らない（`mavenCentral()` のみ）。依存は `xyz.stargazy:feedpulse-picker:X.Y.Z` / `xyz.stargazy:feedpulse-compose:X.Y.Z`。
