# 下游接入 Maven 仓库

FIST Kit 3.x（`com.power4j.fist3`） 通过三个通道发布，Maven Central 不保证有最新版本，但**总有一个通道可用**（Cloudsmith 为权威源）。

| 通道 | 地址 | 定位 |
|---|---|---|
| Maven Central | `https://repo1.maven.org/maven2/` | 版本可能滞后（fist-kit 家族默认不发） |
| **Cloudsmith**（权威源） | `https://dl.cloudsmith.io/public/power4j/fist3-release/maven/` | 最新版本一定在这里 |
| GitHub Pages 静态仓 | `https://power4j.github.io/maven-public/` | 应急备用 / SNAPSHOT |

## 前置说明

- Cloudsmith 仓已配置 Maven Central **upstream**（Cache and proxy）：本地没有的包自动代理 Central，**只需配置 power4j 各仓即可解析全部依赖**，不需要另配 Central。
- Cloudsmith 不再发布 SNAPSHOT；SNAPSHOT 需求走 Pages 静态仓（打开 `<snapshots><enabled>true</enabled>`）。

## 接入方式一：项目 pom.xml profile（推荐）

fist-kit 依赖 tile 等同组织库，profile 需同时声明多个仓库（各仓自带 Central upstream，第三方依赖无需额外配置）：

```xml
<profiles>
  <profile>
    <id>power4j-repos</id>
    <repositories>
      <repository>
        <id>power4j-fist3</id>
        <url>https://dl.cloudsmith.io/public/power4j/fist3-release/maven/</url>
        <releases><enabled>true</enabled><updatePolicy>daily</updatePolicy></releases>
        <snapshots><enabled>false</enabled></snapshots>
      </repository>
      <repository>
        <id>power4j-tile</id>
        <url>https://dl.cloudsmith.io/public/power4j/tile-release/maven/</url>
        <releases><enabled>true</enabled><updatePolicy>daily</updatePolicy></releases>
        <snapshots><enabled>false</enabled></snapshots>
      </repository>
    </repositories>
  </profile>
</profiles>
```

按需激活：

```bash
mvn -Ppower4j-repos compile
```

## 接入方式二：settings.xml profile（多项目共用）

```xml
<settings>
  <profiles>
    <profile>
      <id>power4j-repos</id>
      <repositories>
        <!-- 同上，仓库声明与方式一相同 -->
      </repositories>
    </profile>
  </profiles>
  <activeProfiles>
    <activeProfile>power4j-repos</activeProfile>
  </activeProfiles>
</settings>
```

## 接入方式三：私有 Nexus 聚合（企业内网推荐）

内网环境不通外网时，在私有 Nexus 上为本通道建立 proxy 仓库：
| Nexus proxy 仓 | 远端地址 |
|---|---|
| `power4j-fist3` | `https://dl.cloudsmith.io/public/power4j/fist3-release/maven/` |
| `power4j-tile` | `https://dl.cloudsmith.io/public/power4j/tile-release/maven/` |
| （可选）`power4j-pages` | `https://power4j.github.io/maven-public/` |

将其纳入组仓（group）后，构建机指向组仓即可，应用零配置。Nexus 缓存还能抵御远端抖动。

## 注意事项

### mirrorOf 陷阱

构建机 `settings.xml` 若配置了 `<mirrorOf>*</mirrorOf>`（常见于强制走内网 Nexus 的场景），pom/profile 里的仓库会被镜像拦截而失效。需排除：

```xml
<mirror>
  <id>internal-nexus</id>
  <mirrorOf>*,!power4j-fist3,!power4j-tile</mirrorOf>
  <url>https://nexus.example.com/repository/maven-public/</url>
</mirror>
```

（id 与 repository 的 `<id>` 对应；走 Nexus proxy 方案则无需排除。）

### 缓存延迟

- Cloudsmith：发布后分钟级可拉。
- Pages：经 Fastly CDN，`max-age=600`，发布后最多 **10 分钟**才全球可见；发布后立刻构建拉不到新版属正常。

### 版本策略

- Maven Central 可能缺少最新版本；如果依赖解析失败且确认新版本已发布，优先接入本 profile。
- release 版本一经发布不可覆盖，请勿在依赖中锁定不存在的版本号。

### SNAPSHOT 接入（特殊需求）

默认不发布 SNAPSHOT。确有需要时，在 profile 中给对应仓库打开 snapshots 或添加 Pages 仓：

```xml
<repository>
  <id>power4j-pages</id>
  <url>https://power4j.github.io/maven-public/</url>
  <releases><enabled>true</enabled></releases>
  <snapshots><enabled>true</enabled><updatePolicy>always</updatePolicy></snapshots>
</repository>
```

SNAPSHOT 变更频繁，`updatePolicy=always` 会显著增加构建时间，仅建议临时调试使用。
