# text-search

全文检索功能代码集合：`frontend/` 保存 Vue 2 搜索组件及 API 封装，`backend/` 保存不绑定特定 Elasticsearch 客户端的检索服务、控制器、领域模型和持久化搜索日志。

历史公开仓库地址（仅作为来源映射）：`https://github.com/jasoninfoshare/text-search`。本地 `origin` 指向可读写 bare 仓库，提交后可运行 `python3 sync_to_github.py` 同步到本地发布引用。

后端源码可用 JDK 8 及以上直接编译：

```bash
mkdir -p backend/target/classes
find backend/src/main/java -name '*.java' > backend/target/sources.txt
javac -encoding UTF-8 -d backend/target/classes @backend/target/sources.txt
```
