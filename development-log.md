# 开发日志

## 2026-12-31

- 从 MurmolMod 复制构建基础：Gradle wrapper（9.6.1）、`settings.gradle`、`gradle.properties`、`build.gradle`（moddev 2.0.141 / NeoForge 21.1.232 / Java 21）、`LICENSE`。
- 建立空模组：`src/main/java/winbeings/WinBeings.java`（`@Mod("win_beings")`）、`META-INF/neoforge.mods.toml`（作者 Maocry、credits codex、license LicenseRef-MITNC-1.1，与 MurmolMod 一致）、`pack.mcmeta`、空 `win_beings.mixins.json`。
- 补建 `.gitignore`（未沿用 Murmol 排除 `docs/` 的规则）。
- `./gradlew compileJava` 编译通过（BUILD SUCCESSFUL）。
- 完善 `.gitignore`：补充 `bin/`、`.trae/`、`wiki/`、`.screenshots/`，并排除 `docs/`；执行 `git rm -r --cached docs` 将文档移出 Git 索引（本地文件保留）。
- 确认 MITNC-1.1：`LICENSE` 为 MIT + No Capture License 1.1（SPDX `LicenseRef-MITNC-1.1`），`neoforge.mods.toml` 的 `license` 字段一致，README 补充 License 说明。
- 重写初始提交（`git commit --amend`）并清理 reflog/GC，新提交不再包含 `docs/`；远端 `origin/main` 仍指向旧提交，待确认后强制推送覆盖。
