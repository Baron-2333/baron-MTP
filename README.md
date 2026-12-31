# B23-MTP · Model Texture Porting

Minecraft Java 26.3、26.4、26.4.1 / Fabric Loader 0.20.1+ / Java 25。纯客户端，无需 Fabric API 或原素材模组。

- 铁砧将钻石或下界合金头盔改名为 `女巫帽`：铁砧输出、背包、手持、掉落时显示 Trickster 的立体帽，戴上后也显示该帽子。
- 铁砧将铁剑改名为 `铁刀`：铁砧输出、背包、第一／第三人称手持、掉落时显示 Farmer’s Delight 的铁刀。
- **More Hats 2.0：** 额外 76 款帽子，可用钻石或下界合金头盔。原版英文名区分大小写、保留括号；在 F7 图鉴先展开来源和款式，再选具体外观；同款多色用第一个颜色作封面，分组按钮显示颜色数量。左栏滚轮逐行浏览；搜索可用中英文、拼音和首字母。选中后查看预览区的所需物品和铁砧名称，再复制原名。例如 `Crown [gold]`、`Knighthelmet`、`Divingmask [3]`。
- 进世界按默认 `F7` 打开材质图鉴，点选材质看自己皮肤的 3D 穿戴或手持预览。可在 `选项 → 控制 → 按键绑定 → 杂项` 修改快捷键。预览区左键拖动左右旋转、右键拖动绕躯干中心上下旋转；鼠标移到预览区滚轮缩放（25%–250%）；点击「复位」恢复正面和默认大小。点击「复制名称」后，到铁砧按 `Ctrl+V` 粘贴。头部、胸部、腿部、脚部、手持各有分页；预览保留玩家的实际装备，只替换选中的部位；「随机装扮」只在当前页抽一项，不累加其他部位。预览不改背包或实际装备。
- 名称精确匹配。只在实际显示替代模型时隐藏附魔闪光与盔甲纹饰，原物品的组件、附魔效果和纹饰数据不变；未换模物品仍按原版显示。

从 Release 选择与游戏版本完全对应的 `b23-mtp-1.0.0+mc<游戏版本>.jar` 放进 Fabric 实例的 `mods` 目录，只保留一个版本。进单人测试世界用铁砧分别改名，查看输出槽、背包和地面掉落；按 F5 看穿戴并换回未改名头盔。打开图鉴切换两项，确认预览关闭后装备没变。

## 离线构建

```powershell
python -B build.py --jdk 'C:\path\to\jdk-25' --meta 'D:\modrinth\meta'
```

可加 `--minecraft 26.3`、`--minecraft 26.4` 或 `--minecraft 26.4.1`（默认 26.3）。使用 Modrinth 已缓存的对应游戏版本和 Fabric Loader 0.20.1 库；构建运行原版 `ItemStack` 测试并校验 Mixin 签名和资源。无需联网。

## 素材来源

- [MoreDeco 2.1](https://modrinth.com/resourcepack/moredeco/version/vpegr9XD)：Webber / _Webber_3，CC BY 4.0。只收录 143 款可穿戴头饰，支持原包英文、俄文精确改名，用钻石或下界合金头盔。不包含卡牌、手持物、家具或任何原版覆盖。来源与改动见 `MoreDeco-NOTICE.txt`。

- [Artifacts](https://github.com/ochotonida/artifacts/tree/4b67278df94e4d3669119f1abb24a1c3a758afe1)：仅移植点名的 9 件外观。`跃兔鞋`（Bunny Hoppers）用钻石或下界合金靴子；`通气管`、`夜视仪`、`塑料饮水帽`、`新型饮水帽`、`村民草帽`、`迷信之帽`、`钓鱼佬帽`、`牛仔帽`用钻石或下界合金头盔。MIT，原贴图与相关穿戴网格，见 `Artifacts-NOTICE.txt`；中英文铁砧名均可触发，英文区分大小写；旧名 `新颖饮水帽` 仍可用。不引入饰品栏或特殊能力。

- [Trickster](https://codeberg.org/trans-fish/trickster/src/commit/eb779508fff7dfb722260667e6837d155715d299)：`src/main/resources/assets/trickster/{models/item/witch_hat.json,textures/item/witch_hat.png}`。MIT，Copyright (c) 2024 enjarai；模型文件署名 Crephan。保留贴图和原几何，迁移贴图引用到本模组命名空间。
- [Farmer’s Delight](https://github.com/vectorwing/FarmersDelight/tree/f4e3ccee470ccb2c20055859af4032a69ff89978)：`src/generated/resources/assets/farmersdelight/models/item/iron_knife.json` 和 `src/main/resources/assets/farmersdelight/textures/item/iron_knife.png`。MIT，Copyright (c) 2020 vectorwing；只迁移贴图引用。

- [More Hats 2.0](https://modrinth.com/resourcepack/more-hats/version/riuuyy2b)（Ililii_/lilyqls，Modrinth 发布账号 oiioooiiiooi）：[CC BY 4.0](https://creativecommons.org/licenses/by/4.0/)。只移植上游命名规则引用的帽子和依赖，改为独立命名空间与钻石／下界合金头盔载体；几何、头部变换、PNG 和动画时间保持原样。署名、改动和原包校验值见 `More-Hats-NOTICE.txt`。

上游 MIT、CC BY 4.0 许可与署名位于 `src/main/resources/META-INF/licenses/`，随 JAR 分发。未包含上游代码、玩法、音效或音乐。
