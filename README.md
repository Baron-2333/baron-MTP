# B23-MMP · Model Material Porting

Minecraft Java 26.3 / Fabric Loader 0.20.1+ / Java 25。纯客户端，无需 Fabric API 或原素材模组。

- 铁砧将钻石头盔改名为 `女巫帽`：玩家戴上时显示 Trickster 的立体帽；物品栏仍显示钻石头盔。
- 铁砧将铁剑改名为 `铁刀`：第一／第三人称手持时显示 Farmer’s Delight 的铁刀；物品栏和掉落物不变。
- 名称精确匹配。只改客户端渲染，不注册物品、不改原物品组件、耐久、护甲、附魔或攻击行为。

将 `build/libs/b23-mmp-0.1.0.jar` 放进 26.3 Fabric 实例的 `mods` 目录。进单人测试世界用铁砧分别改名；按 F5 看穿戴并换回未改名头盔，确认原版外观恢复。铁刀在手中看，背包图标保持原样。

## 离线构建

```powershell
python -B build.py --jdk 'C:\path\to\jdk-25' --meta 'D:\modrinth\meta'
```

使用 Modrinth 已缓存的 26.3 / Fabric 0.20.1 游戏和库；构建运行原版 `ItemStack` 测试并校验 Mixin 签名和资源。无需联网。

## 素材来源

- [Trickster](https://codeberg.org/trans-fish/trickster/src/commit/eb779508fff7dfb722260667e6837d155715d299)：`src/main/resources/assets/trickster/{models/item/witch_hat.json,textures/item/witch_hat.png}`。MIT，Copyright (c) 2024 enjarai；模型文件署名 Crephan。保留贴图和原几何，迁移贴图引用到本模组命名空间。
- [Farmer’s Delight](https://github.com/vectorwing/FarmersDelight/tree/f4e3ccee470ccb2c20055859af4032a69ff89978)：`src/generated/resources/assets/farmersdelight/models/item/iron_knife.json` 和 `src/main/resources/assets/farmersdelight/textures/item/iron_knife.png`。MIT，Copyright (c) 2020 vectorwing；只迁移贴图引用。

上游 MIT 原文在 `src/main/resources/META-INF/licenses/`，随 JAR 分发。未包含上游代码、玩法、音效或音乐。
