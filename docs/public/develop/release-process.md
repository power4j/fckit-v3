# 版本发布流程

## 概述

本项目使用 `${revision}` 统一管理版本号，通过 Git tag 触发 GitHub Actions 自动发布到 Cloudsmith。Maven Central 与 GitHub Pages 静态仓为辅助通道。

## 发布通道

| 通道 | workflow | 触发方式 | 定位 |
|---|---|---|---|
| **Cloudsmith** (`power4j/fist3-release`) | `cloudsmith-release.yml` | push tag 自动 | **主通道**，权威源，总是有最新版本 |
| **Maven Central** | `oss-deploy.yml` | 仅手工触发 | 辅助通道。org 级 File Count 配额有限，fist-kit 家族默认不发 Central |
| **GitHub Pages** (`power4j.github.io/maven-public`) | `pages-release.yml` | 仅手工触发 | 应急备用 / SNAPSHOT 类需求 |

> 下游接入方式见 [docs/public/develop/downstream-setup.md](downstream-setup.md)。

## 分支策略

| 分支 | 用途 |
|---|---|
| `master` | 正式发布基线，每次发布打 tag |
| `dev` | 日常开发集成分支 |
| 功能分支 | 从 `dev` 拉出，完成后合并回 `dev` |

## CI 触发规则

| 触发条件 | 执行动作 |
|---|---|
| push 到 `master` / `dev` | 编译 + 测试（`ci.yml`） |
| push 任意 tag | 发布到 Cloudsmith（`cloudsmith-release.yml`） |
| 手工 dispatch | 发布到 Maven Central（`oss-deploy.yml`）或 GitHub Pages（`pages-release.yml`） |

---

## 正式版发布流程

以发布 `X.Y.Z`（支持预发布后缀，如 `3.16.0` 或 `3.16.0-rc1`）为例，当前开发版本为 `X.Y.0-SNAPSHOT`。项目根目录的 `release.sh` 已自动化以下主流程步骤，直接运行按提示输入版本号即可；以下为手动流程。

### 第一阶段：发布版本

**Step 1：确保 dev 分支测试全部通过**

```bash
git checkout dev
./mvnw test
```

**Step 2：dev 合并到 master**

```bash
git checkout master
git pull origin master
git merge dev --no-ff -m "feat: release X.Y.Z"
```

**Step 3：修改版本号为发布版**

编辑根 `pom.xml`：

```xml
<revision>X.Y.Z</revision>
```

**Step 4：提交版本变更**

```bash
git add pom.xml
git commit -m "chore: bump version to X.Y.Z"
```

**Step 5：打 tag 并推送（触发自动发布）**

```bash
git tag vX.Y.Z
git push origin master
git push origin vX.Y.Z
```

推送 tag 后，GitHub Actions 的 `cloudsmith-release.yml` 会自动发布到 Cloudsmith `fist3-release` 仓。

**Step 6（可选）：发布到 Maven Central**

如确需发布到 Maven Central（例如重要 GA 版本希望被 Central 检索），在仓库 Actions 页手工运行 `Publish to the Maven Central (manual)`。注意 org 级配额限制，非必要不执行。

**Step 7（可选）：发布到 GitHub Pages 静态仓**

应急场景下在 Actions 页手工运行 `Publish to GitHub Pages (maven-public)`。该通道也用于对外提供 SNAPSHOT 版本。

---

### 第二阶段：开启下一开发版本

**Step 8：确认 Actions 发布成功**

在仓库 Actions 页确认 `Publish to Cloudsmith (release)` 运行通过。

**Step 9：master 上升版本为下一 SNAPSHOT**

编辑根 `pom.xml`：

```xml
<revision>X.Z.0-SNAPSHOT</revision>
```

> 正式 GA 发布后通常递增次版本号（例如发布 `3.16.0` 后升为 `3.17.0-SNAPSHOT`）；预发布版（如 `3.16.0-rc1`）可保持 `3.16.0-SNAPSHOT` 直至 GA。

**Step 10：提交并推送**

```bash
git add pom.xml
git commit -m "chore: bump version to X.Z.0-SNAPSHOT"
git push origin master
```

**Step 11：同步回 dev**

```bash
git checkout dev
git merge master --no-ff -m "chore: sync X.Z.0-SNAPSHOT from master"
git push origin dev
```

---

## 流程图

```text
功能分支 ──merge──► dev ──merge──► master
                               │
                    [修改版本 X.Y.Z，打 tag]
                               │
                         vX.Y.Z ──push──► Cloudsmith 自动发布（主通道）
                               │
                     （可选）手工 dispatch ──► Maven Central / Pages
                               │
                       [确认 Cloudsmith 发布成功]
                               │
                    [修改版本 X.Z.0-SNAPSHOT]
                               │
                         push master ──merge──► dev
```

---

## 注意事项

- 打 tag 前必须确认 `pom.xml` 中版本号已改为发布版（不含 `-SNAPSHOT`）
- `examples/` 和 `benchmarks/` 模块配置了 `maven.deploy.skip=true`，不会被发布
- Cloudsmith 通道依赖 Actions Secrets：`CLOUDSMITH_USERNAME`、`CLOUDSMITH_API_KEY`（`fist3-release` 仓已配 Maven Central upstream，下游配置组织仓即可解析全部依赖）
- Maven Central 通道依赖 Secrets：`MAVEN_GPG_KEY`、`MAVEN_GPG_PASSPHRASE`、`MAVEN_CENTRAL_USERNAME`、`MAVEN_CENTRAL_PASSWORD`；GPG 签名必须可用
- GitHub Pages 通道依赖 Secret：`GH_MAVEN_PUBLIC_TOKEN`（`power4j/maven-public` 的 Contents R/W PAT）
- 发布后 Cloudsmith 为分钟级可拉；Pages 经 CDN 缓存最多约 10 分钟可见；Maven Central 在审核发布完成前不可用
- 脚本自动化见项目根目录 `release.sh`，在 `dev` 分支直接运行后按提示输入版本号即可：
  ```bash
  ./release.sh
  # 提示输入发布版本（如 3.16.0 或 3.16.0-rc1），脚本自动添加 v 前缀生成 tag
  # 提示输入下一版本基础号（如 3.17.0 或 3.16.0），脚本自动添加 -SNAPSHOT 后缀
  ```
