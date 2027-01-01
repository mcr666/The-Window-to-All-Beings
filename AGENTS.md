# Agent 指南：代码分区、功能与项目约束

> 给后续接手本项目的 Agent 阅读。需求以 `docs/main.md` 为准，参考源码路径见 `docs/source.md`，历史改动见 `docs/development-log.md`。

## 1. 项目概览

- 模组名：The Window to All Beings（众生之窗），模组 id `win_beings`
- 平台：Minecraft 1.21.1 / NeoForge 21.1.232 / Java 21 / ModDevGradle 2.0.141（Gradle Wrapper 9.6.1）
- 主题：中式修仙与魔法，致敬《罗小黑战记》
- 根包：`winbeings`；客户端专用代码放在 `winbeings.client` 或以 `@OnlyIn(Dist.CLIENT)` 标注
- 参考源码目录（见 `docs/source.md`）：NeoForge 文档、SSC / SSC-Extras、MurmolMod、NeoOrigins、Dragon Survival 等，**只读参考，禁止修改**

## 2. 项目约束（必须遵守）

1. **不要擅自编译或运行**：每次完成代码修改后，需等用户明确要求（如"编译一下""runclient看看"）才执行 `./gradlew compileJava` 或 `./gradlew runClient`。静态检查（JSON 合法性、javap 核对 API 签名等）可以做。
2. **每次改动后更新 `docs/development-log.md`**：按日期追加简要中文记录（改了什么、涉及哪些类、未编译验证则注明）。
3. **只做被要求的事**：不额外重构、不添加未被请求的功能或兼容层；改动尽量限定在相关文件。
4. **语言**：与用户交流用中文；代码注释、文档、界面文案用中文（英文只放 `en_us.json` 对应翻译）。
5. **`docs/main.md` 是需求来源**：不要擅自改写；发现需求留白或歧义（如智力如何增长、灵力数值、能力习得方式）先向用户确认。
6. **两端与资源同步**：新增 `zh_cn.json` 语言键时同步补 `en_us.json`；改动后校验 JSON。新增 mixin 记得登记到 `resources/win_beings.mixins.json`。
7. **设计风格**：纯数据定义用 record（如 `Race`、`RaceTraits`、`RaceData`），行为逻辑放 Service/Manager（如 `RaceService`）；服务端权威，客户端仅通过同步缓存读取（如 `RaceService` 的 `CLIENT_RACES`）。
8. **上下文管理**：会话较长时及时总结进度，避免旧上下文污染后续修改（历史上出现过语言键被误覆盖的问题，改文件前先 Read 现状）。
9. **后台进程/日志**：`runClient` 会以前台窗口方式常驻，需后台运行；`run/logs/latest.log` 含中文，检索时用 `grep -a`。
10. **汉化文本写法**：不要进行过于详细的描述，一句话带过即可。

## 3. 代码分区与职责

### 3.1 入口与注册

| 文件 | 职责 |
| --- | --- |
| `winbeings/WinBeings.java` | 模组主类 `@Mod("win_beings")`，注册 DeferredRegister（物品、附件等） |
| `winbeings/config/WBConfig.java` | 客户端配置（`ModConfigSpec`）：`client.renderForelegs`“渲染前腿”总开关（默认 true），控制非人类第一人称身体渲染 |
| `winbeings/config/WBServerConfig.java` | 服务端配置（`ModConfig.Type.SERVER`，随世界存档并同步客户端）：`mind.*Requirement` 智力三阶段升级所需点数（默认 100/250/1000，最高阶段内部统一为 `WISE`，配置键 `wiseRequirement`）；`spirit.*XpPerLevel` 灵力各阶段每级所需修炼值（默认 初心 100 / 妖兽 250 / 妖精与道士 500 / 半仙 1000 / 仙 2000 / 半神 5000 / 神 10000）；`modifications.enableReachModification` 是否启用触及距离修改、`enableInventoryModification` 是否启用背包空间修改、`allowBodySizeAdjustment` 是否允许调整体型（默认均 true） |
| `winbeings/registry/WBItems.java` | 注册 `win_beings:spirit_teller`（述灵物品）、`win_beings:chronicle`（岁月史书，史诗稀有度管理员物品）、`win_beings:rainbow_flower`（彩虹之花）、`win_beings:lost_remnant_soul`（迷失的残魂，移植自 Murmol）、`win_beings:broken_remnant_soul`（破碎残魂，流浪猎人掉落物）、`win_beings:beast_soul`（妖兽的残魂，移植自 Murmol）、`win_beings:curse_essence`（诅咒精华，原创合成材料）、`win_beings:soul_flayer`（窃魂使者，钻石斧级武器，自带夺灵者 III）、`win_beings:spirit_bottle`（生灵之瓶）、`win_beings:claw_fruit`（爪棘果，合并移植自合金爪尖与魔法肉球）、`win_beings:feral_neck_support`（兽性颈托，移植自 ssc-extras） |
| `winbeings/registry/WBBlocks.java` | 方块与方块实体注册：`win_beings:bear_trap`（捕兽夹）与 `win_beings:cursed_bear_trap`（诅咒捕兽夹），均为薄层、无碰撞箱、含水状态、触发状态 `TRIGGERED`、红石输出，方块属性对齐铁栅栏（`requiresCorrectToolForDrops`、硬度 5.0、爆炸抗性 6.0）；共用一个 `bear_trap` 方块实体类型 |
| `winbeings/registry/WBEntities.java` | 注册实体类型 `win_beings:spirit`（灵，碰撞箱 0.5×0.5、`MobCategory.MISC`、`clientTrackingRange(6)`、`updateInterval(20)`）、`win_beings:spirit_bottle`（生灵之瓶投掷物，0.25×0.25、`clientTrackingRange(4)`、`updateInterval(10)`）与 `win_beings:wandering_trapper`（流浪猎人，中立可交易生物，0.6×1.95、`MobCategory.CREATURE`、`clientTrackingRange(80)`、`updateInterval(3)`） |
| `winbeings/registry/WBCreativeTabs.java` | 注册本模组专属创造模式物品分类栏 `win_beings:main`（标题键 `itemGroup.win_beings.main`，图标为述灵），收录全部模组物品与修炼药水/喷溅/滞留/药箭 |
| `winbeings/registry/WBMobEffects.java` / `WBPotions.java` | 注册状态效果 `win_beings:cultivation`（修炼，图标同述灵）与药水 `win_beings:cultivation`（修炼药水，3 分钟）；监听 `RegisterBrewingRecipesEvent`，粗制药水 + 迷失的残魂酿造 |
| `winbeings/registry/WBParticles.java` | 注册粒子类型 `win_beings:pawprint`（爪印，`SimpleParticleType`） |
| `winbeings/registry/WBAttachments.java` | 注册数据附件 `win_beings:race`（`RaceData`）、`mind`（`MindData`）、`spirit`（`SpiritData`）、`appearance`（`AppearanceData`）、`clawthorn`（`ClawthornData`）、`abilities`（`AbilityData`，`copyOnDeath`） |
| `winbeings/attachment/RaceData.java` | 玩家种族数据（`ResourceLocation` codec，`NONE` 表示未选择，`copyOnDeath`） |

### 3.2 物品与事件

| 文件 | 职责 |
| --- | --- |
| `winbeings/item/SpiritTellerItem.java` | 述灵：堆叠 1、稀有度 RARE；右键客户端打开界面；`appendHoverText` 物品描述不接智力过滤 |
| `winbeings/item/RainbowFlowerItem.java` | 彩虹之花：堆叠 16、稀有度 RARE；`getName` 与 `appendHoverText` 用 `RainbowText.rainbow(String)` 生成逐字彩虹渐变动画文本；右键服务端仅非人类打开调色界面（`AppearanceService.openAppearance(player, true)`），打开不消耗，确认时由服务端校验并消耗；贴图为 36 帧色相轮转动态贴图（`.mcmeta` `frametime: 2`） |
| `winbeings/item/RainbowText.java` | 逐字彩虹渐变动画组件工具：按 `Util.getMillis()` 4 秒周期循环，相邻字符色相偏移 0.06，每次调用按当前时间重建 `MutableComponent` |
| `winbeings/item/ChronicleItem.java` | 岁月史书：堆叠 1、稀有度 EPIC；仅权限等级 ≥ 2 的玩家可用；`use` 射线 8 格寻找瞄准的其他在线玩家（无则自己）并发送状态快照，`interactLivingEntity` 选中被交互的在线玩家（非玩家回落自己）；无权限时动作栏提示 |
| `winbeings/chronicle/ChronicleService.java` | 岁月史书服务端逻辑：`applyEdit` 再次校验管理员权限（≥2）与目标在线后，按 action 修改目标玩家的种族/智力阶段/灵力阶段/灵力等级/授予、移除、选中、重置能力，操作失败动作栏提示并回发最新 `ChronicleStatePayload` 刷新界面 |
| `winbeings/item/CollarItem.java` | 项圈饰品基类：构造参数 `cursed` 控制是否自带绑定诅咒（野性/缚灵为 true，普通项圈为 false）；堆叠 1、实现 `Equipable`（头盔槽）、右键装备；诅咒款在 `inventoryTick`/`use` 通过 `EnchantmentHelper.updateEnchantments` 补上绑定诅咒（`minecraft:binding_curse`） |
| `winbeings/item/CollarEquipment.java` | 项圈与兽性颈托佩戴检测：`isFeralizingWorn` / `isSpiritLockerWorn` / `isTamingWorn` / `isCollarWorn`（任意项圈）/ `isFeralNeckSupportWorn`，`getWornCollar` / `getWornNeckSupport` 返回头盔槽或 Curios 项链槽中佩戴的物品（渲染用），装有 Curios 时通过 `CuriosCompat.findEquipped` 查询 |
| `winbeings/item/FeralNeckSupportItem.java` | 兽性颈托（移植自 ssc-extras 的 feral_neck_support）：堆叠 1、稀有度 RARE、实现 `Equipable`（头盔槽）、右键装备；`inventoryTick`/`use` 通过 `CollarItem.ensureBindingCurse` 补上绑定诅咒（生存模式不可取下，创造/旁观例外） |
| `winbeings/neck/FeralNeckSupportService.java` | 兽性颈托服务：`isNeckLocked`（佩戴、存活且非旁观；玩家构造期间 `gameMode` 为空时放行）、`pitchCenter`（狐族兽形/游泳/鞘翅飞行 0°，直立 -90°）、`clampPitch`（以中心 ±45° 夹取，即四足朝前 ±45°、直立朝上 ±45°） |
| `winbeings/event/FeralNeckSupportEvents.java` | 兽性颈托事件：`PlayerTickEvent.Post` 每 tick 将佩戴者的 `xRot`/`xRotO` 夹回锁定范围（客户端与服务端均生效，覆盖形态切换等场景） |
| `winbeings/taming/TamingLeashData.java` | 拴绳数据附件：`holderEntityId`（同步给客户端渲染）、`holderUuid` / `anchorPos`（服务端持久化）、`restrictive`（是否限制交互：驯服项圈为 true，`/wab lock` 指令为 false）；`isLeashed()` 判断是否被拴住 |
| `winbeings/taming/TamingLeashService.java` | 拴绳服务：`attachToPlayer`/`attachToKnot`/`detach`、`attachByCommand`/`attachToPositionByCommand`、`lockToEntity`/`lockToPosition`（指令拴玩家或 `Leashable` 生物）、`tieNearbyToFence`、`releaseFromKnot`、`tick`（校验项圈/存活、超过 6 格拉向持有者/锚点、超过 10 格断开、栅栏失效自动断开；`restrictive` 表示项圈拴系，用于项圈取下断开与掉落拴绳）、`restricted`（被拴住且佩戴驯服项圈时禁止挖掘/放置/攻击，无论拴住来源；创造/旁观只受移动牵引限制；佩戴其他项圈或未佩戴项圈不限制） |
| `winbeings/event/TamingLeashEvents.java` | 项圈拴绳事件：玩家右键佩戴任意项圈者用拴绳牵引（`CollarEquipment.isCollarWorn`）/由持有者右键解开、右键栅栏拴系、右键栅栏结释放；`AttackEntityEvent` / `LeftClickBlock` / `BlockEvent.BreakEvent` / `BlockEvent.EntityPlaceEvent` 对 `restricted` 玩家拦截攻击、挖掘与放置并提示 `message.win_beings.taming_collar.restrained`；驯服项圈佩戴者（非创造/旁观）只能攻击 `Enemy` 敌对生物（排除流浪猎人），否则拦截并提示 `message.win_beings.taming_collar.attack_restricted` |
| `winbeings/client/taming/TamingLeashRenderer.java` | 拴绳客户端渲染：`RenderPlayerEvent.Post` 从佩戴者颈部向持有者/栅栏结/固定锚点绘制 `RenderType.leash()` 绳线 |
| `winbeings/item/ClawthornItem.java` | 爪棘果：堆叠 16、营养 0、始终可食、使用时长 24 tick；食用完成调用 `ClawthornService.toggle` 切换肉垫 / 爪尖状态并显示描述 |
| `winbeings/item/SpiritBottleItem.java` | 生灵之瓶：堆叠 64，仿照原版附魔之瓶（`ProjectileItem`），投掷 `ThrownSpiritBottle` 并播放附魔之瓶投掷音效，支持发射器 |
| `winbeings/compat/CuriosCompat.java` | Curios 可选兼容（仅 `ModList.isLoaded("curios")` 时加载）：`FMLCommonSetupEvent` 注册四个项圈与兽性颈托为 `ICurioItem`（支持右键装备到项链槽；`canUnequip` 创造/旁观放行，其余仅无绑定诅咒时可取下；`onEquip` 为诅咒款与兽性颈托补绑定诅咒），`isEquipped`/`findEquipped` 查询饰品栏 |
| `winbeings/client/collar/CollarModel.java` | 项圈实体模型（Blockbench 导出，64×64）：`band`、`buckle` 基础部件，`lock`（含 `lockin_r1` 与子组 `jewelry`）；提供 `renderBase` 与 `renderLock` |
| `winbeings/client/collar/CollarRenderer.java` | 项圈与兽性颈托头部渲染：取 `CollarEquipment.getWornCollar`（为空时回退 `getWornNeckSupport`），按物品选择独立贴图（`collar.png` / `feralizing_collar.png` / `spirit_locker_collar.png` / `feral_neck_support.png`），挂到传入的头部 `ModelPart`；`lock` 仅在 `EnchantmentHelper.has(stack, PREVENT_ARMOR_CHANGE)` 时渲染；另提供懒加载模型重载供 `FoxFormRenderer` 兽形调用 |
| `winbeings/client/collar/CollarLayer.java` | 玩家头部渲染层：挂到 `PlayerRenderer`，跳过第一人称与狐族兽形，调用 `CollarRenderer.renderOnHead` |
| `winbeings/client/collar/CollarClientEvents.java` | 注册 `CollarModel` 层定义并在 `EntityRenderersEvent.AddLayers` 为 default/slim 玩家渲染器添加 `CollarLayer` |
| `winbeings/block/BearTrapBlock.java` | 捕兽夹方块（移植自 Trapcraft 的 BearTrapBlock）：`entityInside` 触发夹住所有生物与兽形非人类玩家（创造/旁观豁免），夹住时 `TRIGGERED=true` 并输出红石信号；右键可收起未夹住实体的夹子；破坏方块时释放被困实体；支持含水；`isCursed()` 区分普通/诅咒变种 |
| `winbeings/block/CursedBearTrapBlock.java` | 诅咒捕兽夹方块：继承 `BearTrapBlock` 并置 `cursed=true`，独立 `MapCodec` |
| `winbeings/block/BearTrapBlockEntity.java` | 捕兽夹方块实体（移植自 Trapcraft 的 BearTrapTileEntity）：NBT 持久化被困实体 UUID；tick 校验被困实体存活与位置，每 2 秒造成 1 点伤害；生物通过 `DoNothingGoal` 禁止移动/跳跃；玩家被困时按方块类型把诅咒标记传给 `BearTrapEvents.trapPlayer` |
| `winbeings/event/BearTrapEvents.java` | 捕兽夹对玩家的限制：服务端维护被困玩家表（位置 + 诅咒标记），每 tick 拉回捕兽夹中心并清空移动；拦截 `AttackEntityEvent`（所有捕兽夹）；仅诅咒捕兽夹额外拦截 `BlockEvent.BreakEvent` / `BlockEvent.EntityPlaceEvent`、施加失明（每 tick 刷新 40 tick）、并通过 `isSpiritRestricted` 向 `AbilityService` / `SpiritMana` 提供灵力封锁判定；捕兽夹方块不在原位时自动解除 |
| `winbeings/entity/WanderingTrapperEntity.java` | 流浪猎人（移植自 WanderingTrapper 并改造）：继承 `AbstractVillager` + `RangedAttackMob`；交易列表 `TrapperTrades`；用弓远程攻击 `Monster`；对智力 ≤ 原始（`PRIMAL`）的兽形非人类玩家有敌意但只抱起不攻击（创造/旁观/已拴绳豁免）；抱起玩家 5 秒内挣扎失败则戴上驯服项圈并拴在猎人身上；死亡掉落 1~3 个破碎残魂与 1~3 个诅咒精华；支持自然生成后的停留与离开（`despawnDelay`） |
| `winbeings/trapper/TrapperTrades.java` | 流浪猎人交易列表（3 级）：一级 1 绿宝石→16 箭、5 绿宝石→2 皮革、1 兔脚→3 绿宝石；二级 5 绿宝石→弓、2 绿宝石→拴绳、6 绿宝石→捕兽夹；三级 8 绿宝石→生灵之瓶、1 妖兽的残魂→2 绿宝石、64 绿宝石+1 书→夺灵者 V 附魔书 |
| `winbeings/trapper/TrapperGrabService.java` | 抱起服务：维护玩家→猎人映射；路由客户端挣扎按键；失败时为玩家戴驯服项圈（已佩戴驯服项圈则跳过；项圈固定戴头盔槽，装有 Curios 时额外在项链饰品槽戴上兽性颈托；被替换的头盔/项链返还背包，满则丢弃）并调用 `TamingLeashService.attachToEntity` 拴在猎人身上 |
| `winbeings/trapper/TrapperSpawner.java` | 流浪猎人自然生成（移植自 WanderingTrapperSpawner）：类似流浪商人的定时生成，仅寒冷生物群系（`getBaseTemperature() <= 0`），生成后设置停留时间并限制活动范围 |
| `winbeings/event/TrapperGrabEvents.java` | 流浪猎人事件：被抱起玩家每 tick 清空移动，拦截攻击、破坏、放置、左右键交互；每 tick 驱动 `TrapperSpawner` |
| `winbeings/event/SpiritTellerEvents.java` | 玩家登录首次发放述灵（`Player.PERSISTED_NBT_TAG` 标记 `win_beings_spirit_teller_given` 防重复，背包满不写标记） |
| `winbeings/event/SpiritDropEvents.java` | 生物死亡掉落“灵”：监听 `LivingDeathEvent`，排除玩家与盔甲架，总点数 `ceil(最大生命值 / 10)` 经 `SpiritEntity.award` 掉落；击杀者主手带“夺灵者”时按等级乘 `1 + 0.05×等级` 并向上取整，另有 `2.5%×等级` 概率额外掉落迷失的残魂；击杀者拥有不祥之兆效果时以 5% 概率额外掉落诅咒精华；掠夺者队长（`Pillager#isCaptain`）、劫掠兽、卫道士、唤魔者死亡时以 50% 概率额外掉落诅咒精华 |
| `winbeings/event/RaceEvents.java` | 登录/重生/换维度/每 tick 补应用种族属性与同步；拦截非人类与村民/流浪商人/铁傀儡交互 |
| `winbeings/event/ClawthornEvents.java` | 爪棘果合并效果：每 tick 维护击退抗性 +50% 与空手攻击 +3 修饰符（靴子禁用改由 `ArmorRules` 统一处理）；`BreakSpeed` 空手挖掘 ×4；`LivingFallEvent` 摔落伤害 ×0.5；`AttackEntityEvent` 徒手蓄力攻击附带横扫（范围伤害 + 击退 + 横扫粒子 / 音效）；登录/重生/换维度同步 |
| `winbeings/event/AbilityEvents.java` | 灵力能力事件：登录/重生时 `ensureEntitlement` + 同步、换维度同步；`AttackEntityEvent` 在焰刃持续期间（5 秒）为目标附加 5 秒着火与火焰粒子 |

### 3.3 种族系统（`winbeings.race`）

| 文件 | 职责 |
| --- | --- |
| `Race.java` | 纯数据：id、nameKey、descriptionKey、traitKeys、icon、order、traits |
| `RaceTraits.java` | 种族规则数据：nonHuman、交互距离、攻击加成、背包限制、NPC 规则、scale、dietTag |
| `RaceRegistry.java` | 注册表：当前 `win_beings:human`（人类）与 `win_beings:fox`（狐，非人类） |
| `RaceService.java` | 读写种族、应用/补应用属性修饰符（`win_beings:race/block_reach`、`entity_reach`、`attack_damage`、`scale`，会随灵力阶段与化形状态变化；`enableReachModification=false` 时不修改触及距离）、食性倍率（肉 ×1.5、植物 ×0.5，化形/人类 ×1.0）、客户端种族缓存与同步 |
| `InventoryRules.java` | 背包锁定规则：非人类初始仅 9 格快捷栏；妖兽阶段每级解锁半排（`level*9/2` 格）；妖精及以上与人类相同（27 格）；已解锁背包格死亡保留（灵质空间）；`enableInventoryModification=false` 时不锁定背包且不保留灵质空间 |
| `ArmorRules.java` | 护甲穿戴规则（参考 Changed）：狐族兽形不能穿戴头盔以外的盔甲（胸/腿/脚，含鞘翅），化形或人类不受限；爪棘果生效（非旁观）时禁止脚部槽（靴子）；附有“薛定谔”附魔的盔甲豁免上述限制（`isBlocked(player, slot, stack)`）；`isBlocked` 供 canEquip / setItemSlot / 快捷移动判断，`enforce(player)` 每 tick 与设置种族时强制卸下并退回背包（满则掉落，爪棘果卸靴时提示 `no_boots`） |

### 3.3.1 智力系统（`winbeings.mind`）

| 文件 | 职责 |
| --- | --- |
| `MindLevel.java` | 智力四阶段（动物/原始/简单/最高阶段 `WISE`）与进入点数门槛（按 `WBServerConfig.mind.*Requirement` 配置累加，默认累计 100 / 350 / 1350 点）；最高阶段内部统一为 `WISE`，妖精显示“灵智”、人类显示“智慧”（`displayKey(nonHuman)` / `descriptionKey(nonHuman)` 切换语言键，`byId("sapient")` 兼容映射到 `WISE`） |
| `MindData.java` | 玩家智力数据（`points` 以 0.01 点为单位、已发现生物群系集合），`level()`、`progress()` |
| `MindRequirements.java` | 阶段权限规则：工具/基础工具、书籍/药水、原始可读判定（非工具/药水、无耐久、普通稀有度）、功能性方块与简单黑名单（红石/附魔台/锻造台/酿造台） |
| `UnreadableText.java` | 低智力乱码样式（保留原文 + `§k` 乱码 + 清空悬停/点击） |
| `MindService.java` | 读写智力、自然增长（每秒 +0.05；佩戴野性项圈时改为每秒 -0.1 且不增长）、行为增减（群系 +10 / 成就 +5 / 经验等级 +5 / 生肉 -1 / 熟肉 +1，动作栏统一提示“智力+X”）、阶段切换副作用（清配方/重发配方/关界面）、登录/重生按配置门槛校正点数（`ensureValid`）、权限判定（创造/旁观不受智力限制；看不懂描述的物品不可使用，药水在原始及以下不可用且描述乱码）、动作栏提示与同步 |

### 3.3.2 灵力系统（`winbeings.spirit`，本轮只做到等级升级与阶段效果）

| 文件 | 职责 |
| --- | --- |
| `SpiritStage.java` | 灵力阶段枚举（平凡/初心/妖兽/妖精/道士/半仙/仙/半神/神），`maxLevel` 为阶段内最高等级（神无上限），含种族限制与 `nextFor` 跳阶段 |
| `SpiritData.java` | 玩家灵力数据（阶段 id、阶段内等级、修炼进度、是否化形），`totalLevel(nonHuman)` 计算总等级 |
| `SpiritService.java` | 升级/降级/设置阶段、自动修炼累积（需“修炼”状态且每秒消耗 1 点原版经验值转化 1 点修炼值，每级需求按阶段读取 `WBServerConfig.spiritXpPerLevel`）、`addCultivation`（灵实体拾取直接增加修为）、修炼门控（非平凡阶段且智力≥简单；佩戴缚灵项圈时禁止修炼与阶段/等级变化）、阶段效果应用（属性、尺寸、背包刷新，并调用 `AbilityService.ensureEntitlement` 校正能力名额）、化形开关、同步 |
| `spirit/CultivationEffect.java` | “修炼”状态效果（`MobEffectCategory.BENEFICIAL`，图标 `textures/mob_effect/cultivation.png` 取自述灵首帧） |
| `SpiritMana.java` | 灵力值（法力值）服务：上限 `100 + 总等级×10`、停止消耗灵力 3 秒（60 tick）后每 tick 回复总上限的 0.25%（每秒 5%）、`setMana`/`addMana`/`consume`（消耗时重置回复延迟）、同步与客户端缓存（客户端 `getMana` 按真实时间指数平滑逼近同步值，使 HUD 逐帧连续增长而非每 10 tick 跳变）；已接入能力系统扣蓝；佩戴缚灵项圈时灵力始终为 0：`getMana` 直接返回 0，`tickRegen` 将存档值清零并同步（禁止回复、设置与消耗），`SpiritService.setData` 规范化时也强制为 0，因此任何需要灵力的能力均无法使用 |

### 3.3.3 外观调色与体型系统（`winbeings.appearance`）

| 文件 | 职责 |
| --- | --- |
| `AppearancePart.java` | 调色部位枚举：瞳孔（pupil）、虹膜（iris）、主要颜色（primary）、次要颜色（secondary）、第三颜色（third）、肉垫（paw_pads） |
| `AppearanceData.java` | 玩家外观数据（六部位 RGB 颜色 + 体型档位 0/1/2 = 75%/100%/125%），默认狐族配色，`CODEC`，`withColor/withSize/sizeScale/sanitize` |
| `AppearanceService.java` | 外观数据读写（服务端附件 `win_beings:appearance` / 客户端同步缓存）、`setAppearance`（仅非人类，写数据并触发 `RaceService.applyAttributes` 与同步；`allowBodySizeAdjustment=false` 时强制体型 100%）、`openAppearance`、广播同步 |
| `client/gui/AppearanceScreen.java` | 调色与体型界面（参考 Dragon Survival 编辑器，羊皮纸 420×236）：左侧模型预览 + 三档体型按钮（75%/100%/125%）；中间五部位列表（带色块）；右侧色相/饱和度/明度滑条 + 当前色块 + RGB 输入框（`EditBox`，可输入 `#RRGGBB`/`RRGGBB`，即时生效）；左下角图标按钮：随机（`textures/gui/random_main/hover.png`，20×20，对全部五个部位同时随机取色）与全部重置（`textures/gui/color_reset_main/hover.png`，24×24，重置五个部位颜色为默认）；底部取消/确认（确认发 `SaveAppearancePayload`） |

### 3.3.4 爪棘果系统（`winbeings.clawthorn`，移植自 `changed_mythic_beasts` 的合金爪尖 + 魔法肉球）

| 文件 | 职责 |
| --- | --- |
| `ClawthornData.java` | 纯数据 record：`active`（是否已长出肉垫与爪尖），`CODEC`，附件 `win_beings:clawthorn`（`copyOnDeath`） |
| `ClawthornService.java` | 状态读写（服务端附件 / 客户端同步缓存）、`toggle`（切换并动作栏提示）、`syncAll`/`broadcast` 同步、修饰符 id 常量 `win_beings:clawthorn/knockback`、`win_beings:clawthorn/attack_damage` |

### 3.3.5 灵实体（`winbeings.entity`）

| 文件 | 职责 |
| --- | --- |
| `entity/SpiritEntity.java` | “灵”实体（仿照原版 `ExperienceOrb`）：漂浮/重力/入水与岩浆/贴墙/跟随玩家/同值合并/6000 tick 消失/受击消灭/拾取延迟；`value` 经 `SynchedEntityData` 同步供客户端选择 4×4 图集帧（档位同原版经验球）；`award(ServerLevel, Vec3, int)` 静态生成入口 |
| `entity/ThrownSpiritBottle.java` | 生灵之瓶投掷物（仿照原版 `ThrownExperienceBottle`）：重力 0.07，命中播放水瓶破碎事件 2002，在落点以 1~10 点随机值调用 `SpiritEntity.award` 生成灵实体并销毁 |
| `client/entity/SpiritEntityRenderer.java` | 灵实体渲染器（复刻原版经验球公告板渲染），贴图 `textures/entity/spirit.png` 为灰度蒙版，顶点色染成天蓝色并随时间脉动 |
| `client/SpiritEntityClientEvents.java` | 在 `EntityRenderersEvent.RegisterRenderers` 注册灵（自定义渲染器）与生灵之瓶投掷物（原版 `ThrownItemRenderer`）的渲染器 |

- 拾取逻辑：`SpiritEntity#playerTouch` 调用 `SpiritService.addCultivation(player, value)` 直接增加修为进度（累积满级自动升级并保留溢出进度）；`canCultivate` 不满足或佩戴缚灵项圈时返回 false，实体保留在地上不被消耗；成功拾取播放原版经验球拾取音效。
- 生灵之瓶（`win_beings:spirit_bottle`）：投掷命中后随机生成 1~10 点灵实体（经 `award` 按档位拆分）；配方为 8 个迷失的残魂围住 1 个玻璃瓶（`data/win_beings/recipe/spirit_bottle.json`），并加入创造模式页签。
- 生物掉落：`winbeings.event.SpiritDropEvents` 监听 `LivingDeathEvent`，生物（排除玩家与盔甲架）死亡时在死亡位置掉落“灵”，总点数为 `ceil(最大生命值 / 10)`（经 `award` 按档位拆分）。
- “夺灵者”附魔（`win_beings:soul_flayer`）：数据驱动 JSON 定义于 `data/win_beings/enchantment/soul_flayer.json`（最高 V 级、主手武器类 `#minecraft:enchantable/weapon`），`winbeings.enchantment.WBEnchantments` 提供 `ResourceKey` 与读取主手等级的辅助；击杀生物时每级使灵掉落量 +5%（总点数乘 `1 + 0.05×等级` 后向上取整），并以每级 +2.5% 概率额外掉落 1 个迷失的残魂。
- “薛定谔”附魔（`win_beings:schrodinger`）：数据驱动 JSON 定义于 `data/win_beings/enchantment/schrodinger.json`（最高 IV 级、`#minecraft:enchantable/armor`、`slots: ["armor"]`）；附魔盔甲不渲染模型与贴图（`SchrodingerArmorLayerMixin` 取消 `HumanoidArmorLayer.renderArmorPiece`），可被兽形玩家与爪棘果爪尖玩家穿戴（`ArmorRules` 豁免），耐久损耗结算后按 `40% - 等级×10%` 概率额外消耗一倍（`ItemStackSchrodingerMixin` 修改 `hurtAndBreak` 的损耗量，IV 级为 0%）。
- 灵也可通过 `/summon win_beings:spirit` 或后续调用 `SpiritEntity.award` 获得。

### 3.3.6 灵力能力系统（`winbeings.ability`，当前实装 10 个能力）

> 32 个能力逐个的制作进度与实现方式见 `docs/abilities.md`，实装新能力后同步更新该文档。

| 文件 | 职责 |
| --- | --- |
| `AbilityCategory.java` | 系别枚举：御灵系（`yuling`）/造物系（`creation`）/锁御系（`locking`）/生灵系（`life`）/心灵系（`mind`）/空间系（`space`） |
| `AbilityElement.java` | 御灵系元素枚举：金（`metal`）/木（`wood`）/水（`water`）/火（`fire`）/土（`earth`），可由 id 解析 |
| `SpiritAbility.java` | 32 个灵力能力定义（纯数据枚举）：id、系别、御灵元素、是否独占（塑造/治愈/豪夺）、是否主动、灵力消耗、冷却 tick、是否已实装（`implemented`）；当前实装 10 个：滋养 10/3s、速掘 15/30s、焰刃 15/10s、巨力 20/30s、治愈 25/10s、豪夺 25/15s、雾隐 20/10s、寒流 25/10s、韧化（被动 0/无冷却）、清洗 40/60s；未实装能力可被命令授予与展示，但不参与随机获取且无法施放；32 个能力的 `ability.win_beings.<id>.name` 语言值统一带系别前缀（中文“<系别>·<能力名>”，如“御灵系·滋养”；英文“<Category> · <Name>”），所有显示名称的位置自动生效 |
| `AbilityData.java` | 纯数据 record：`owned`（已拥有能力 id 列表）、`selected`（当前选中的主动能力 id），`CODEC`，附件 `win_beings:abilities`（`copyOnDeath`） |
| `AbilityService.java` | 能力服务：读写数据与客户端缓存、`ownedAbilities`/`selectedAbility`/`has`、`grant`/`grantElement`/`revoke`/`setSelected`/`reset`/`resetForRace`、`ensureEntitlement`（按阶段与智力里程碑补发名额；智力低于“简单”时直接跳过且 `entitledPicks` 返回 0，待智力达到“简单”后再补发，创造/旁观豁免；人类 道士 1 / 仙 2 / 半神 3 / 神 5，非人类 初心 1 / 妖精 2 / 半神 3 / 神 5；已拥有御灵元素自动补齐至多 2 个已实装子能力；独占能力成神前与所有其他能力互斥）、`activate`（快捷键 R 施放：校验缚灵项圈、智力≥简单（不足提示 `message.win_beings.mind.blocked`）、选中/主动/冷却/已实装/灵力，执行效果后扣蓝并进入冷却；只有唯一主动能力时自动选中）、`cycleSelected`（快捷键 G：在已拥有主动能力中按拥有顺序循环切换当前选中能力，动作栏提示 `message.win_beings.ability.switched`“切换至：<系别·能力名>”；无主动能力时提示 `none_selected`）、冷却表与焰刃计时表、`isFlameBladeActive` 与 `tryOffsetDurabilityLoss`（韧化）均校验智力≥简单，创造/旁观豁免、`sync` |
| `AbilityEffects.java` | 10 个已实装能力效果：滋养（视线方块骨粉，含水草）、速掘（急迫 30s）、焰刃（记录 5 秒火焰增益）、巨力（力量 30s，等级随修为阶段：初心 I / 妖兽 II / 妖精·道士 III / 半仙 IV / 仙及以上 V）、治愈（视线生物或自身回复 8 点生命）、豪夺（魔法伤害 6 并自愈 50%）、雾隐（周围 8 格其他生物失明 8s + 缓慢 II 8s 与水雾粒子/音效）、寒流（周围 6 格其他生物冻结 tick 提升至 200，并将 6 格立方范围内完整水方块（水源 `LEVEL=0`）替换为冰，流动水/水合方块不转化，附雪花粒子/音效）、清洗（5 格目标：玩家目标经 `MindService.cleanse` 强制智力清零为动物 10 秒，生物目标经 `CleanseHelper` 临时 NoAI 10 秒，附 WITCH 粒子与幻术师音效）；韧化为被动，由 `ItemStackToughenMixin` 调 `AbilityService.tryOffsetDurabilityLoss` |
| `CleanseHelper.java` | 清洗对生物的效果：以实体持久化数据 `win_beings_cleanse_until` / `win_beings_cleanse_prev_noai` 记录截止时间与原 AI 状态并 `setNoAi(true)`，由 `AbilityEvents.onEntityTick` 每 tick 检查 `tickMob` 到期恢复（跨区块卸载/重载仍可恢复） |

### 3.4 网络（`winbeings.network`）

| 文件 | 职责 |
| --- | --- |
| `WBNetwork.java` | payload 注册 |
| `ChooseRacePayload.java` | C→S 选择种族（只能选一次） |
| `SyncRacePayload.java` | S→C 同步玩家种族 id |
| `SyncMindPayload.java` | S→C 同步玩家智力点数（发给本人，供经验条与低智文本使用），并带 `showPopup` 标记触发智力变动 HUD |
| `SyncSpiritPayload.java` | S→C 广播玩家灵力阶段/等级/当前等级修炼进度/化形状态（发给所有在线玩家，供界面与化形渲染使用；修炼进度变化时额外同步给本人，客户端仅在阶段/等级/化形变化时刷新实体维度） |
| `SyncManaPayload.java` | S→C 同步当前灵力/灵力上限给本人（供灵力条 HUD 使用） |
| `SyncAppearancePayload.java` | S→C 广播玩家外观（五部位颜色 + 体型） |
| `SaveAppearancePayload.java` | C→S 保存外观（调色与体型界面确认时发送；含 `consumeRainbowFlower` 标记，为 true 时由 `AppearanceService.confirmFromGui` 校验并消耗彩虹之花，不在背包则调色失败不保存） |
| `OpenAppearanceGuiPayload.java` | S→C 通知客户端打开调色与体型界面（选完非人类种族或 `/wab color` 时 `consumeRainbowFlower=false`；彩虹之花使用时为 true） |
| `SyncClawthornPayload.java` | S→C 广播玩家肉垫与爪尖状态（供渲染层与第一人称手臂读取） |
| `SyncAbilityPayload.java` | S→C 同步玩家已拥有灵力能力与当前选中能力给本人 |
| `UseAbilityPayload.java` | C→S 请求施放当前选中的灵力能力（快捷键 R） |
| `SwitchAbilityPayload.java` | C→S 请求循环切换当前选中的主动能力（快捷键 G），由服务端 `AbilityService.cycleSelected` 处理 |
| `ChronicleStatePayload.java` | S→C 岁月史书界面快照：目标实体 id/名称/UUID、种族 id、智力点数、灵力阶段与等级、食性标签（`effectiveDietTag` 可为 null，构造器统一规范化为空串）、已拥有能力列表与当前选中能力（仅发给使用物品的管理员，用于打开或刷新设置界面） |
| `ChronicleEditPayload.java` | C→S 岁月史书单次设置请求（目标 UUID、action、value），由服务端校验权限后应用并回发最新快照 |
| `SyncTrapperGrabPayload.java` | S→C 同步被流浪猎人抱起时的挣扎状态（是否被抱起、当前按键、挣脱条强度、已抱起 tick） |
| `TrapperStrugglePayload.java` | C→S 被抱起玩家按下的挣扎方向键（0 前 / 1 右 / 2 后 / 3 左） |
| `SyncTrapperGrabbedPayload.java` | S→C 广播某个玩家是否正被流浪猎人抱起（所有观察者用于播放 `feral_sleep` 抱起动画） |
| `WinBeingsClientHooks.java` | 客户端收到同步后写入 `RaceService` / `MindService` / `SpiritService` / `AppearanceService` / `ClawthornService` / `AbilityService` 缓存，并按包打开对应界面（含 `ChronicleScreen` 打开/刷新） |

### 3.5 客户端（`winbeings.client`）

| 文件 | 职责 |
| --- | --- |
| `WinBeingsClient.java` | 打开界面总入口：未选种族 → `RaceSelectionScreen`，已选 → `SpiritTellerScreen` |
| `WBKeyMappings.java` | 注册默认 `Y` 键（打开述灵，`KeyConflictContext.IN_GAME`）、`R` 键（施放灵力能力，`key.win_beings.ability`）与 `G` 键（切换灵力能力，`key.win_beings.switch_ability`） |
| `WBClientEvents.java` | `ClientTickEvent.Post` 消费按键：Y 不检查背包打开述灵；R 在无界面时发送 `UseAbilityPayload`；G 在无界面时发送 `SwitchAbilityPayload` |
| `SpiritTellerState.java` | 述灵界面展示数据：种族/食性（化形后按人类食性）、智力阶段与阶段内进度（经验条；文本为精确到整数的`当前/所需`）、修为（具备修炼资格且拥有“修炼”状态时显示`阶段 lv.N（总等级 M） 当前修炼值/每级所需`，否则显示“-”）、`showIntelligenceHint`、`canCultivate` |
| `SpiritReviewState.java` | 审视界面展示数据：当前物种、智力阶段名与描述、灵力阶段/等级与描述、灵力系已拥有能力列表（无能力时显示“尚未觉醒”） |
| `review/ReviewNotifier.java` | 审视内容变更聊天提示：登录时 `capture` 记录基线，状态变更后调用 `notifyIfChanged` 对比物种/智力/灵力/灵力系四段，对变化段向玩家本人发送聊天消息（名称+描述；灵力系段发送已拥有能力列表）；已在种族设置、智力阶段变化、灵力升级/设置、能力获取/移除后调用 |
| `MindClientEvents.java` | 客户端低智文本：物品提示在动物阶段强制食物为“食物/吃的或不太能吃的”、其余乱码；原始阶段仅非工具且普通稀有度无耐久物品可读 |
| `hud/SpiritManaHud.java` | 灵力条 HUD（`LayeredDraw.Layer`，注册在 `VanillaGuiLayers.AIR_LEVEL` 上方）：参考 DragonSurvival `MagicHUD`——快捷栏上方右侧一排 9 个 9×9 图标（`textures/gui/mana_icons/empty.png` 打底、`full.png` 裁剪填充），基于原版 `mc.gui.rightHeight` 定位并 `+= 10` 向上占位，自然位于饥饿值与氧气值（有则）上方；按上限百分比填充，每格分 4 个四分位（共 36 阶），图标条右侧垂直居中绘制青色 `当前/上限` 文本；不满时显示，回满后保留 3 秒（末 1 秒渐隐）再隐藏 |
| `hud/MindChangeHud.java` | 智力变动 HUD（`LayeredDraw.Layer`，注册在 `VanillaGuiLayers.EXPERIENCE_BAR` 上方）：智力变动后在屏幕左下角（`x=6`，不占用 `leftHeight/rightHeight`，不挤饥饿条）弹出 5 秒；贴图 `assets/win_beings/textures/gui/mind_icons.png`（27×10，9×10 一格：从左至右为空/满/半满），一排 10 个图标；进度按 1/20 向上取整为半格单位（满格=2/20、半满=1/20），偶数单位全满格、奇数补一个半满图标；左上文字“智力：<阶段> 当前/所需”，结束前 1 秒淡出；由 `SyncMindPayload.showPopup` 触发 |
| `hud/TrapperGrabHud.java` | 被流浪猎人抱起时的挣扎界面（参考 Changed 的 `GrabOverlay`）：屏幕中央显示需按下的方向键图标（`textures/gui/grab_escape_keys.png`，实际键位名居中），下方显示挣脱进度条（`textures/gui/grab_progress_bar_player.png`） |
| `trapper/WanderingTrapperModel.java` | 流浪猎人模型（移植自 WanderingTrapper）：64×64，含头部/帽子/鼻子/身体/外套/四肢，支持持弓瞄准与近战姿势 |
| `trapper/WanderingTrapperRenderer.java` | 流浪猎人渲染器：贴图 `textures/entity/wandering_trapper.png`，附带 `CustomHeadLayer` 与 `ItemInHandLayer` |
| `trapper/TrapperClientEvents.java` | 客户端 mod 总线：烘焙流浪猎人模型并注册渲染器 |
| `trapper/TrapperGrabClientState.java` | 客户端保存的挣扎状态（由 `SyncTrapperGrabPayload` 更新） |
| `trapper/TrapperGrabClientInput.java` | 客户端挣扎输入：被抱起时检测 WASD 按下边沿并发送 `TrapperStrugglePayload` |
| `SpiritHudEvents.java` | 客户端 mod 总线事件，注册灵力条 HUD、智力变动 HUD 与流浪猎人挣扎 HUD Layer |
| `gui/SpiritTellerScreen.java` | 述灵单页面板（羊皮纸贴图拉伸，360×210）：左上模型预览框、左下玩家名/种族/食性/智力/修为 + 能力系文本（可点击，悬停变色，打开仅含自己已拥有能力的 `AbilityBrowseScreen(ownedOnly=true)`）、右栏提示、底部正中"审视"按钮 |
| `gui/SpiritReviewScreen.java` | "审视"界面（蓝色配色，340×236）：展示当前状态文本，分物种、智力、灵力（含灵力系）三段，`font.split` 自动换行 |
| `gui/ChronicleScreen.java` | 岁月史书设置界面（沿用述灵 360×210 羊皮纸面板布局）：左侧展示目标玩家预览与种族/食性/智力/修为及智力进度条，右侧“设置”区替换述灵提示区，提供种族、智力（仅非人类可改）、灵力阶段、灵力等级、已拥有数量、能力授予（右侧附带“查”按钮打开全能力图鉴：初始选中当前授予候选，点击图鉴右下“选择”后把该能力写入授予行的选中项并返回，面板显示“全部能力 · 选择后填入授予选项”）/移除/选中/重置全部能力等行内左右切换与操作按钮；右下角为“确定”按钮（关闭界面，修改均即时生效），底部居中 footer 提示 |
| `gui/AbilityBrowseScreen.java` | 能力图鉴界面（羊皮纸 420×236）：左侧 `EditBox` 搜索框（按名称/描述/系别/元素/id 实时过滤，Esc 失焦后仍可返回）+ 可滚动能力列表（滚轮翻页，已拥有能力名绿色并带标记点），右侧显示选中能力的名称、系别/元素、已实装/未实装、主动/被动、独占、是否已拥有、灵力消耗、冷却与自动换行描述；底部显示筛选计数与返回按钮；`ownedOnly=true`（述灵入口）时副标题为“仅显示已拥有能力”且无选择按钮；从岁月史书打开时传入 `onSelect` 回调与当前候选，右下角多出“选择”按钮（无选中项时禁用），点击应用回调后返回上一界面 |
| `gui/RaceSelectionScreen.java` | 首次种族选择界面（羊皮纸双栏，420×236）：左侧列表、右侧描述与特质、确认按钮；确认后发 `ChooseRacePayload` |
| `gui/AppearanceScreen.java` | 调色与体型选择界面（羊皮纸 420×236），见 3.3.3 |
| `fox/*` | 狐族外观渲染管线：`FoxModel`（模型，源自 Blockbench 导出的 `fox.java`，无背棘与物品挂点骨骼）、`FoxFormModels`（烘焙 `win_beings:fox`）、`FoxBedrockPlayerAnimator`（基岩动画解释器）、`FoxFormRenderer`（渲染 + 尾部混合 + 第一人称处理 + 颜色叠加层染色 + 兽形四肢渲染爪尖） |
| `clawthorn/*` | 爪棘果渲染（移植自 `changed_mythic_beasts`）：`BodyMesh`（body_morph 网格解析与发射）、`ClawTipsModel`（爪尖第三人称 `renderLimb` / 第一人称 `renderFirstPersonArm` 与 attach 变换）、`PadsModel`（normal / slim 肉垫烘焙）、`ClawthornLayer`（玩家渲染层：非兽形渲染肉垫 + 爪尖，兽形跳过；`isSlimArm`）、`ClawthornClientEvents`（`AddLayers` 挂载到 default / slim 玩家渲染器） |
| `pawprint/*` | 爪印粒子：`PawprintParticle`（扁平 3.2×4 像素贴地水平面片，朝向 = 身体朝向，存活 60 tick 末 20 tick 渐隐；朝向、体型缩放与生成者实体 id 经 `addParticle` 的三个速度参数传入；`halfLength(scale)` 供生成端计算最前端；真实第一人称（FPM 渲染本地玩家、非第三人称）下仅本地玩家自己生成的爪印在渲染时叠加 `FirstPersonLogic.getOffset()`，与偏移后的身体对齐）、`PawprintSpawner`（`RegisterParticleProvidersEvent` 注册；由 `FoxFormRenderer.renderHumanoid` 在 `setupAnim` 后调用，用已摆好姿态的四个模型 Pad 块 `LeftPad_r1`/`RightPad_r1`/`LeftPad_r2`/`RightPad_r2` 计算世界坐标；落地时机严格判定腿部旋转回到初始 0° 且角度误差 ≤2°，须由负向进入误差带（摆动落地侧）；仅贴地爪垫留印（Pad 中心距脚底 ≤0.35×体型，悬空的前爪/手臂 Pad 不留印）；生成位置最前端限制不超过玩家静止姿态前爪 Pad 着地最前端（静止保持 25 tick 后按前爪 Pad 立方体角点实测并归一缓存）；条件为有灵力阶段（非平凡）的狐族兽形、贴地行走、非旁观/隐形/界面预览） |
| `firstperson/*` | 内置第一人称渲染系统（移植自 FirstPersonModel 2.4.5，仅客户端）：`FirstPersonManager`（渲染状态）、`FirstPersonLogic`（偏移/激活判断，含 Murmol 狐族后向偏移兼容）、`FirstPersonRenderEvents`（取消 `RenderHandEvent`）、各访问接口 |

### 3.6 Mixin（`winbeings.mixin`，登记在 `resources/win_beings.mixins.json`）

- 通用：`PlayerEatMixin`（食性倍率 + 生熟肉智力增减）、`InventoryLockMixin`（背包锁格、拾取跳过锁定格、无可用已解锁栏位时 `add` 入口直接返回失败以阻止创造模式满包清零物品、死亡保留灵质空间背包格）/ `SlotLockMixin`（锁定格禁止放入/取出、低智力禁止取走合成结果）、`RecipeBookMenuMixin`（低智力禁止配方书一键摆放）、`ServerPlayerMixin`（动物阶段不发放配方）、`FoxDimensionsMixin`（狐族碰撞箱/眼高，化形后恢复人形）、`VillagerHostilesSensorMixin`（村民恐惧未化形且智力<灵智的非人类）、`IronGolemMixin`（铁傀儡攻击同条件非人类）、`ItemStackArmorMixin`（覆盖 `canEquip`，兽形禁止非头盔盔甲）、`ItemStackToughenMixin`（注入 `ItemStack.hurtAndBreak(int, ServerLevel, LivingEntity, Consumer)` 的 `setDamageValue` 调用前，玩家拥有韧化时调 `AbilityService.tryOffsetDurabilityLoss` 抵消最终耐久损耗并取消写入）、`ItemStackSchrodingerMixin`（`@ModifyVariable` 修改 `hurtAndBreak` 的损耗量：薛定谔附魔按 40%-等级×10% 概率翻倍耐久损耗）、`PlayerArmorSlotMixin`（`setItemSlot` 拒绝兽形非头盔盔甲并退回主手，薛定谔附魔盔甲豁免）、`InventoryMenuArmorMixin`（快捷移动时把被禁止的盔甲槽改为主手/背包处理，薛定谔附魔盔甲豁免）、`FeralNeckSupportLookMixin`（`@ModifyVariable` 拦截 `Entity.setXRot` 并在 `Entity.turn` 返回时夹取 `xRot`/`xRotO`，佩戴兽性颈托时锁定头部俯仰）
- 客户端 `mixin/client/`：`FoxPlayerModelMixin`、`FoxPlayerRendererMixin`、`FoxItemInHandLayerMixin`（嘴部持物）、`FoxArmorLayerMixin`（隐藏身体盔甲、头盔跟随）、`SchrodingerArmorLayerMixin`（附有薛定谔附魔的盔甲不渲染）、`FoxCapeLayerMixin`、`FoxElytraLayerMixin`、`AbstractContainerScreenMixin`（未解锁背包栏位用原版背景色 `0xFFC6C6C6` 覆盖 18×18 栏位）、`ItemStackNameMixin`（低智物品名/食物简称）、`SignRendererMixin`（低智告示牌文字改用 `§k` 乱码闪烁样式重绘，保留原版缩放/颜色/发光描边逻辑）、`ClawthornFirstPersonArmMixin`（`PlayerRenderer#renderHand` 尾部按手臂姿态渲染第一人称爪尖）；以及 `client/firstperson/*` 第一人称渲染 mixin
- 客户端第一人称 `mixin/client/firstperson/`（移植自 FPM）：`FirstPersonLevelRendererMixin`、`FirstPersonPlayerRendererMixin`、`FirstPersonLivingEntityRendererMixin`、`FirstPersonModelPartMixin`、`FirstPersonPlayerMixin`、`FirstPersonAgeableListModelMixin`、`FirstPersonRenderLayerMixin`、`FirstPersonEntityRenderDispatcherMixin`、`FirstPersonFishingHookRendererMixin`、`FirstPersonElytraLayerMixin`、`FirstPersonCustomHeadLayerMixin`、`FirstPersonArmorLayerMixin`

### 3.7 资源（`src/main/resources`）

- `META-INF/neoforge.mods.toml`、`pack.mcmeta`、`win_beings.mixins.json`
- `assets/win_beings/`：
  - `models/item/spirit_teller.json`
  - `models/item/chronicle.json`、`models/item/feralizing_collar.json`、`spirit_locker_collar.json`、`collar.json`、`taming_collar.json`、`feral_neck_support.json`、`claw_fruit.json`、`spirit_bottle.json`
  - `textures/item/spirit_teller.png` + `.mcmeta`（动态贴图，复制自 MurmolMod 的 `murmol_soul_anim`，4 帧 28×28）
  - `textures/item/chronicle.png`（岁月史书贴图，由用户提供的 `The Astral Tome.png` 复制）
  - `textures/item/feralizing_collar.png`、`spirit_locker_collar.png`、`collar.png`（普通项圈图标由野性项圈图标改为皮革棕+铁灰扣并去除宝石）、`taming_collar.png`（驯服项圈图标，用户提供）、`feral_neck_support.png`（兽性颈托图标，复制自 ssc-extras）、`claw_fruit.png`（用户提供的 `claw_fruit.png`）
  - `textures/entity/collar.png`、`feralizing_collar.png`、`spirit_locker_collar.png`、`feral_neck_support.png`（四种项圈/颈托实体模型 64×64 独立贴图，初始复制自用户提供的 `collar.png`，待用户分别绘制）
  - `textures/item/spirit_bottle.png`（生灵之瓶贴图，复制自原版 `experience_bottle.png`）
  - `data/win_beings/recipe/spirit_bottle.json`、`data/win_beings/advancement/recipes/spirit_bottle.json`（生灵之瓶配方与解锁进度）
  - `data/win_beings/recipe/collar.json`、`data/win_beings/advancement/recipes/collar.json`（普通项圈配方与解锁进度）
  - `blockstates/bear_trap.json`、`models/block/bear_trap_{open,closed}.json`、`models/item/bear_trap.json`、`textures/block/bear_trap.png`（捕兽夹方块状态、开/合模型与贴图，移植自 Trapcraft 并替换命名空间）
  - `data/win_beings/recipe/bear_trap.json`（捕兽夹配方：第一排左右两个铁粒，第二排三个铁锭）、`data/win_beings/loot_table/blocks/bear_trap.json`
  - `blockstates/cursed_bear_trap.json`、`models/block/cursed_bear_trap_{open,closed}.json`、`models/item/cursed_bear_trap.json`、`textures/block/cursed_bear_trap.png`（诅咒捕兽夹模型与暗紫染色贴图）
  - `data/win_beings/recipe/cursed_bear_trap.json`（诅咒捕兽夹配方：同一行内普通捕兽夹居中、诅咒精华居两侧）、`data/win_beings/loot_table/blocks/cursed_bear_trap.json`
  - `data/win_beings/recipe/claw_fruit.json`（爪棘果无序配方：诅咒精华 + 苹果 + 妖兽的残魂）
  - `data/win_beings/recipe/spirit_locker_collar.json`、`taming_collar.json`、`feralizing_collar.json`（项圈配方：第二排诅咒精华 + 项圈 + 诅咒精华；其余位置缚灵项圈填破碎残魂、驯服项圈在首/末排中央放拴绳其余填破碎残魂、野性项圈填任意生肉 `win_beings:diet/raw_meat`）
  - `data/win_beings/recipe/feral_neck_support.json`、`data/win_beings/advancement/recipes/feral_neck_support.json`（兽性颈托配方：第一排铁锭/皮革/铁锭，第二排两侧铁锭，第三排铁锭/诅咒精华/铁锭，即 ssc-extras 原配方中的月尘基质替换为诅咒精华）
  - `textures/gui/mana_icons/{empty,full,recovery,reserved}.png`（灵力条 HUD 图标 9×9，复制自 DragonSurvival `mana_icons/sea`；当前用 `empty`/`full`，`recovery`/`reserved` 预留）
  - `textures/gui/icons.png`（旧版灵力条 HUD 的 XP 条贴图，复制自 Irons Spells 'n Spellbooks，当前未引用）
  - `models/body_morph/clawthorn.json`（爪尖网格，复制自 `changed_mythic_beasts`）
  - `textures/body_morph/clawthorn_white.png`、`pad.png`（爪尖与肉垫贴图，复制自 `changed_mythic_beasts`）
  - `particles/pawprint.json`、`textures/particle/pawprint.png`（爪印粒子定义与贴图，贴图为用户提供的 `pawprint.png`）
  - `textures/entities/fox.png`、`textures/entities/form/fox/*`（蒙版/叠加层）、`player_animations/fox_anim.json`
  - `textures/entity/spirit.png`（灵实体贴图，复制自原版 `experience_orb.png`）
  - `textures/entity/wandering_trapper.png`（流浪猎人实体贴图，复制自 WanderingTrapper）、`textures/gui/grab_progress_bar_player.png` 与 `textures/gui/grab_escape_keys.png`（挣扎进度条与方向键图标，复制自 Changed）、`models/item/wandering_trapper_spawn_egg.json`（刷怪蛋模型）
- `data/win_beings/enchantment/soul_flayer.json`（“夺灵者”附魔定义）
- `data/win_beings/enchantment/schrodinger.json`（“薛定谔”附魔定义）
- `data/win_beings/recipe/soul_flayer.json`（窃魂使者配方：第一排钻石/钻石/木棍，第二排空/木棍/诅咒精华，第三排木棍/空/诅咒精华）、`textures/item/soul_flayer.png`、`models/item/soul_flayer.json`
  - `lang/zh_cn.json`、`lang/en_us.json`
- `data/win_beings/tags/item/diet/meat.json`、`diet/plant.json`（狐族食性标签）
- `data/win_beings/tags/item/diet/raw_meat.json`、`diet/cooked_meat.json`（生肉/熟肉智力增减标签）
- `data/curios/tags/item/necklace.json`（四个项圈与兽性颈托的 Curios 项链槽标签，Curios 未安装时无副作用）

### 3.8 文档（`docs/`）

- `main.md`：需求总纲（唯一需求来源）
- `overview.md`：已完成内容与简要功能速览（人机共用）
- `abilities.md`：32 个灵力能力的逐个制作进度与实现方式（含未实装能力的后续方案，随实装更新）
- `source.md`：参考源码目录映射
- `development-log.md`：改动日志
- `../AGENTS.md`：本文件（项目根目录）

## 4. 关键约定

- **命名空间**：所有资源/注册 id 均以 `win_beings:` 开头。
- **种族显示名**：人类显示为 `人类`；**所有非人类（妖精）种族统一显示为 `妖精-<种族名>`**（如 `妖精-狐`，英文 `Fae-Fox`），写在语言键 `race.win_beings.<id>.name`。新增非人类种族时按此格式命名。
- **食性显示**：`screen.win_beings.spirit_teller.diet.meat`（肉食）/ `diet.omnivore`（杂食），由 `Race.traits().dietTag()` 推导（`"meat"` → 肉食，其余 → 杂食）。
- **界面语言键前缀**：`screen.win_beings.<界面>.<项>`；语言文件改完用 `python -c "import json; json.load(...)"` 校验。
- **界面风格**：述灵/种族选择用羊皮纸配色（`0xFF8B6914` 边框、`0xFFF5E6C8` 底、`0xFF5C3A1E` 文字）；审视界面用蓝色（`0xFF2E5C9A` 边框、`0xFF12263F` 底、`0xFFB9D1EE` 文字）。均为自绘 `Screen`，`isPauseScreen()` 返回 false。
- **属性修饰符 id**：`win_beings:race/block_reach`、`win_beings:race/entity_reach`、`win_beings:race/attack_damage`、`win_beings:race/scale`、`win_beings:appearance/size_health`，由 `RaceService` 幂等增删；狐族：初心阶段 2.5/2.5/+2，妖兽阶段 3/3/+2，妖精及以上（未化形）触及同人类 4.5/3.0、攻击仍 +2，化形后全部同人类（无修饰符）。体型倍率（75%/100%/125%）仅非人类兽身形态生效：同时乘入 `race/scale` 的最终值，并给 `MAX_HEALTH` 加 `ADD_MULTIPLIED_BASE` 的 `size-1` 修饰符（20 → 15/20/25），化形与人类为 1.0。
- **外观数据**：`win_beings:appearance` 附件保存六部位 RGB 与体型档位（默认值：主要 0xFBD3C5 / 次要 0xFFFFFF / 第三 0x767573 / 虹膜 0xCDD3CD / 瞳孔 0x5A8F7C / 肉垫 0xBD6464）；颜色调色界面确认时发 `SaveAppearancePayload` 由服务端校验非人类后保存并广播。颜色属于服务端玩家个人数据（`copyOnDeath`），各形态/种族通用同一组六个部位选项，切换种族或化形不会重置。
- **颜色叠加层**：基础贴图 `textures/entities/fox.png`；蒙版/叠加层按形态分类放在 `textures/entities/form/<形态>/`（狐形态为 `textures/entities/form/fox/`）：`fox_layer_color_first.png`（主要颜色，默认 0xFBD3C5）、`fox_layer_color_second.png`（次要颜色，默认 0xFFFFFF）、`fox_layer_color_third.png`（第三颜色，默认 0x767573）、`fox_layer_eye_insight.png`（瞳孔）、`fox_layer_eye_outsight.png`（虹膜）、`fox_layer_paw.png`（肉垫）；新增形态时按 `textures/entities/form/<形态>/` 建目录。瞳孔/虹膜/肉垫为**白色蒙版（透明底）**；主要/次要/第三颜色为**细节贴图**：每像素 = 原蒙版颜色 / 该层每通道最大值（无损归一化，不截断；first 0xFBD3C5、second 0xFFFFFF、third 0x767573），保留原蒙版明度与饱和度变化，渲染时再乘所选颜色，默认颜色下渲染结果与原蒙版逐像素一致（等同"原蒙版 + 颜色滤镜"；若要保留 PNG 原像素则需自定义 GPU shader，未实装）。`FoxFormRenderer` 用 `RenderType.armorCutoutNoCull` 重绘整个模型并传入对应颜色作为顶点色（`0xFF000000 | rgb`），同时 `poseStack.scale(1.002)` 避免与基础面片 z-fighting。`AppearanceScreen` 渲染期间会把草稿写入 `AppearanceService` 客户端缓存以实时预览，关闭时取消则恢复原值、确认则保留。六个部位叠加层均已接入。
- **客户端读取种族/智力/灵力**：客户端不要直接读服务端附件，用 `RaceService.getRace` / `MindService.getLevel` / `SpiritService.getData`（内部走同步缓存）。
- **智力数值**：`MindData.points` 以 0.01 点为单位；阶段门槛为累计 100/350/1350 点（对应 100、250、1000 三级差值，最高阶段为灵智/智慧）；自然增长每秒 +0.05（+5 厘点）；人类默认智慧并下限锁定在智慧（清洗技能会通过 `MindService.cleanse` 绕过该锁定强制清零 10 秒，期间屏蔽自然/行为增减，到期或退出/重生时恢复原智力）。创造/旁观模式不受智力限制（文本、修炼、交互、工具与丢弃拦截均放行）：生存模式下简单之前不能修炼；描述为乱码的物品不可使用（含实体交互），简单后所有文字可读；低智挥舞不可用工具（攻击实体/左键方块）会被拦截并丢弃该工具，所有拒绝提示统一为“你并不明白其中的原理”。野性项圈佩戴时取消自然增长并改为每秒 -0.1（-10 厘点），且临时解除人类智慧下限锁定（摘下后按既有规则回到智慧下限），阶段变化提示区分 `stage_up` / `stage_down`。
- **项圈饰品**：`win_beings:feralizing_collar`（野性项圈）与 `win_beings:spirit_locker_collar`（缚灵项圈）均为堆叠 1、稀有度 RARE、自带绑定诅咒；`win_beings:collar`（项圈）为普通款，无绑定诅咒、无特殊效果，配方为第一排两侧皮革、第二排中央皮革、第三排中央铁锭；`win_beings:taming_collar`（驯服项圈）堆叠 1、稀有度 RARE、自带绑定诅咒，平时无影响。四者均实现 `Equipable` 可戴头盔槽，装有 Curios 时通过 `CuriosCompat` 注册 `ICurioItem` 并打上 `curios:necklace` 标签，右键优先装备到项链槽（无空位/无 Curios 时回落到头盔槽），诅咒款生存模式不可取下（Curios 侧 `canUnequip` 创造/旁观放行，其余按是否存在绑定诅咒判断）。缚灵项圈佩戴时 `SpiritService` 禁止修炼/升级/设阶段，`SpiritMana` 禁止回复/设置/消耗，命令对应操作返回 `message.win_beings.spirit.locked`。佩戴时在玩家头部骨骼渲染项圈模型：人形由 `CollarLayer` 渲染，狐族兽形由 `FoxFormRenderer` 在兽形模型头部调用 `CollarRenderer` 渲染（第一人称隐藏头部时跳过）；`band`/`buckle` 始终显示；`lock`（含 `jewelry` 宝石）仅当物品存在绑定诅咒时显示；三种项圈分别使用独立贴图 `textures/entity/collar.png`（普通/驯服）、`feralizing_collar.png`（野性）、`spirit_locker_collar.png`（缚灵），不再使用渲染器染色。
- **兽性颈托**：`win_beings:feral_neck_support`（兽性颈托 / Feral Neck Support，移植自 ssc-extras，堆叠 1、稀有度 RARE）：与项圈同为颈部饰品，可戴头盔槽，装有 Curios 时注册为项链饰品并加入 `curios:necklace` 标签，右键优先装备到项链槽（否则头盔槽）；一律自带绑定诅咒，生存模式无法取下（创造/旁观例外），但不算作项圈（不可被拴绳牵走）。佩戴且存活、非旁观时锁定头部俯仰：以俯仰中心为中点左右各 45°（四足姿态——狐族兽形/游泳/鞘翅飞行——中心 0° 即只能朝前 ±45°；直立时按 ssc-extras 逻辑中心 -90° 即只能朝上 ±45°），客户端与服务端同时生效（`FeralNeckSupportLookMixin` 拦截 `setXRot`/`turn`，`FeralNeckSupportEvents` 每 tick 夹取兜底）。所有玩家均可佩戴；配方为第一排铁锭/皮革/铁锭、第二排两侧铁锭、第三排铁锭/诅咒精华/铁锭；佩戴时使用独立贴图 `textures/entity/feral_neck_support.png` 在头部渲染（`lock` 因绑定诅咒常显）。
- **项圈牵引**：佩戴任意项圈（`CollarEquipment.isCollarWorn`）的玩家都可被其他玩家用拴绳右键牵走（消耗 1 根拴绳，创造不消耗），持有者右键被拴者解开并掉落拴绳；持有者右键栅栏方块可将 7 格内自己牵着的玩家拴到 `LeashFenceKnotEntity` 上，右键栅栏结释放并掉落拴绳。拴绳状态存于 `TamingLeashData` 附件（`WBAttachments.TAMING_LEASH`，`holderUuid`/`anchorPos`/`restrictive` 持久化，`holderEntityId`/`anchorPos`/`restrictive` 同步客户端；`restrictive=true` 表示项圈拴系，项圈取下时断开并掉落拴绳，指令拴系为 false）；每 tick 服务端校验存活与项圈、超过 6 格拉向持有者/锚点、超过 10 格断开、栅栏被破坏自动断开。只有佩戴驯服项圈的玩家被拴住（无论拴住来源）时才禁止攻击实体、左键/破坏方块、放置方块，并动作栏提示 `message.win_beings.taming_collar.restrained`；佩戴其他项圈或未佩戴项圈不限制操作；创造/旁观只受移动牵引限制；客户端通过 `TamingLeashRenderer` 在 `RenderPlayerEvent.Post` 绘制拴绳。
- **`/wab lock` 指令**：`/wab lock <目标> <持有者>` 或 `/wab lock <目标> <x> <y> <z>`，目标可为玩家或 `Leashable` 生物；玩家目标可拴到任意实体或任意固定锚点，生物目标拴到实体或栅栏结；通过指令拴住时 `restrictive=false`，不要求佩戴项圈，移动牵引仍然生效；若被拴者佩戴驯服项圈，生存模式下仍会限制交互，其他项圈或未佩戴项圈不限制。
- **灵力阶段**：`SpiritStage.maxLevel` 为阶段内最高等级（平凡 0、初心 3、妖兽 5、妖精 10、道士 10、半仙 20、仙 50、半神 100、神无上限）；每阶段初始 1 级（平凡为 0），满级再升一级进入下一可达阶段并重置为 1；`totalLevel` = 已完成阶段最高等级之和 + 当前阶段等级。修炼来源为拥有“修炼”状态时自动累积：每秒将 1 点原版经验值转化为 1 点灵力修炼值，每级所需修炼值按阶段为 初心 100 / 妖兽 250 / 妖精与道士 500 / 半仙 1000 / 仙 2000 / 半神 5000 / 神 10000（`WBServerConfig.spirit.*XpPerLevel` 可调）；无经验或没有“修炼”状态时不累积；平凡阶段不累积（人类需命令/后续触发进入初心）。当前获得“修炼”状态的方式为修炼药水：粗制药水 + 迷失的残魂酿造（3 分钟）。化形开关用 `/wab spirit form <true|false>`；飞行需灵力值（能力系统第 4 条）暂未实现。
- **灵力值（法力值）**：上限 `100 + totalLevel * 10`，停止消耗灵力 3 秒后每 tick 回复总上限的 0.25%（每秒 5%，回复延迟随 `consume` 重置；客户端显示用指数平滑插值实现连续增长），初值/升阶段补满，服务端权威；`SpiritData.currentMana`（`-1` 表示未初始化，读取按上限处理）；`SyncManaPayload` 每 10 tick 或回满时同步给本人；HUD 仅在 `current < max` 时显示（`docs/main.md` 要求“不满时渲染”），样式移植自 Irons Spells 'n Spellbooks。缚灵项圈佩戴时灵力值与修为完全冻结：不回复、不消耗、不升级/降级/设阶段，命令操作会提示已封锁。
- **灵力能力**：定义见 `SpiritAbility`（32 项，当前实装 10 项：滋养、速掘、焰刃、巨力、治愈、豪夺、雾隐、寒流、韧化、清洗）。巨力的力量等级随修为阶段：初心（及平凡）I、妖兽 II、妖精/道士 III、半仙 IV、仙及以上 V。韧化为被动：物品即将损耗耐久时按最终损耗量以 1 灵力/点消耗灵力抵消本次损耗（`ItemStackToughenMixin` → `AbilityService.tryOffsetDurabilityLoss`），灵力不足时正常损耗。清洗为主动（40 灵力/60s）：5 格射线目标，玩家目标 10 秒内智力清零（人类也不例外，期间屏蔽自然/行为增减，到期/退出/重生恢复），生物目标 10 秒内 NoAI，到期恢复；创造/旁观玩家不可作为目标。寒流的“水变成冰”只转化完整水源方块（`Blocks.WATER` 且 `LiquidBlock.LEVEL == 0`），流动水与水合方块不转化。获取名额：人类 道士 1 / 仙 2 / 半神 3 / 神 5；非人类 初心且智力达到简单 1 / 妖精 2 / 半神 3 / 神 5。随机抽取候选仅含已实装能力；御灵系以元素为单位（占 1 个名额），抽中元素后随机赋予该元素已实装子能力至多 2 个，后续实装新子能力会自动补齐；独占能力（塑造/治愈/豪夺）在成神前与所有其他能力互斥（拥有独占后不能再获得其他能力，已有其他能力时也不会抽到独占），成神后解除限制。主动能力通过默认 `R` 键施放当前选中能力（灵力消耗见 `SpiritAbility` 常量，成功施放后扣蓝并进入冷却；缚灵项圈封锁时不可施放），当前选中能力可用 `/wab ability select <能力>` 切换，仅拥有一个主动能力时自动选中。审视界面“灵力系”显示已拥有能力名称并按宽度换行。
- **命令**：`/wab origin get|set|gui`、`/wab mind get|add|set ...`、`/wab spirit get|addlevel|set|form|mana set|add ...`、`/wab ability get|grant|revoke|select|reset ...`（`grant` 支持能力 id 或御灵元素 id）、`/wab color [玩家]`（仅非人类可打开调色界面）（均支持可选玩家参数）。
- **第一人称渲染范围**：内置第一人称真实手臂/前腿渲染仅对非人类（四足形态，`RaceService.isNonHuman`）生效，人类保持原版第一人称手臂；由客户端配置 `renderForelegs`（“渲染前腿”）总开关控制，关闭后所有种族回退原版手臂。
- **爪棘果**：`win_beings:claw_fruit`（爪棘果 / Claw Fruit）食用后在肉垫与爪尖状态间切换（持久附件 `win_beings:clawthorn`，`copyOnDeath`），再次食用收回；合并效果为击退抗性 +50%（合金爪尖 +25% 与魔法肉球 +25%）、主手为空时攻击 +3 且挖掘速度 ×4、摔落伤害 -50%；徒手攻击自带横扫（参考 Changed-Addon-Rework：蓄力 ≥0.9 时对目标周围 1 格内其他生物平摊伤害并击退，附横扫粒子与音效）；长着爪尖时靴子无法穿戴（由 `ArmorRules` 统一禁用脚部槽并退回背包/掉落，提示 `message.win_beings.clawthorn.no_boots`）；创造 / 旁观同参考按旁观豁免（`!isSpectator()`）。渲染：人类与化形人身渲染肉垫 + 爪尖（含第一人称手臂），狐族兽形只渲染爪尖不渲染肉垫（兽形爪尖在 `FoxFormRenderer` 用 `foxForm=true` 后爪偏移绘制，第一人称兽身同样可见）；渲染数据由 `SyncClawthornPayload` 同步到所有在线玩家。
- **爪印粒子**：`win_beings:pawprint` 为扁平 3.2×4 像素贴地水平面片（法线朝上，纹理上方对齐玩家身体朝向），存活 3 秒（60 tick），最后 1 秒线性渐隐；由有灵力阶段（`SpiritService.getStage != MORTAL`）的狐族兽形玩家贴地行走时，四只模型 Pad 块（`LeftPad_r1`/`RightPad_r1`/`LeftPad_r2`/`RightPad_r2`）生成：生成时机严格判定腿部旋转回到初始位置（0°）且旋转误差 ≤2°，并须从负向进入误差带（对应摆动落地侧）；爪印最前端（中心沿身体前向 + 半长）不得超过玩家静止姿态时前爪 Pad 着地最前端的前向位置（按体型缩放），超出则沿身体前向回退；朝向 = 身体朝向（`yBodyRot`），大小 = 外观体型缩放（`AppearanceService.getAppearance().sizeScale()`）。仅客户端生成，无网络包。
- **彩虹之花与调色来源**：`AppearanceService.openAppearance(player)`（`false`：初始选种族、指令）与 `openAppearance(player, true)`（彩虹之花）通过 `OpenAppearanceGuiPayload`/`SaveAppearancePayload` 的 `consumeRainbowFlower` 标记区分；`confirmFromGui` 仅在标记为 true 时要求玩家物品栏（含副手）内存在彩虹之花，存在则消耗 1 个后保存，不存在/非妖精则聊天提示 `message.win_beings.rainbow_flower.fail` 且不保存；`/wab color` 与初始调色不受影响。合成配方：`data/win_beings/recipe/rainbow_flower.json`（中心孢子花，外圈红/橙/黄/黄绿/淡蓝/蓝/紫/品红八色羊毛）。
- **逐字彩虹渐变**：物品名称重写 `Item#getName(ItemStack)`，描述在 `appendHoverText` 添加 `RainbowText.rainbow(String)`；组件在每次查询时重新生成逐字符 `TextColor`，依赖物品名/提示框每帧重建实现动画。动态贴图使用纵向帧条 + `.mcmeta`（`frametime: 2`），不使用物品染色事件。
- **数据类与行为分离**：`Race`/`RaceTraits`/`RaceData`/`MindData`/`SpiritData`/`ClawthornData` 只放数据，规则与副作用放对应 Service。
- **注释与文案**：中文；不使用 emoji。

## 5. 当前实现状态

已完成：
- 内容 0 述灵（物品、首次发放、Y 键、述灵界面、审视界面）
- 内容 1 种族系统（人类 / 狐）：选择界面与数据同步、属性修饰、背包锁格、食性倍率、NPC 交互拦截与恐惧/攻击、狐族外观渲染与尺寸
- 爪印粒子：灵力兽形贴地行走四脚落地留下贴地爪印（3.2×4 像素、3 秒渐隐、随身体朝向与体型缩放）
- 内容 2 智力系统：五阶段与门槛、自然增长与行为增减、动作栏提示、阶段权限（方块交互/放置/物品与工具使用/合成与配方/告示牌/物品名与提示乱码、食物简称）、述灵与审视界面接入
- 内容 3 灵力等级系统（升级部分）：阶段/等级/总等级、自动修炼累积、修炼门控、升级动作栏提示、妖兽背包扩展与触及、妖精背包与化形（外观/尺寸/食性/交互/攻击）、灵质空间死亡保留、命令与界面接入
- `RaceService.isHuntedByHumans` 已收紧为：非人类且未化形且智力 < 灵智
- 内置第一人称渲染系统（移植 FPM 2.4.5，含 Murmol 狐族头隐藏/嘴叼物品/后向偏移兼容；无外部 FPM 依赖）
- 外观调色与体型（部分）：调色与体型界面、`win_beings:appearance` 数据与同步、选择非人类后/`/wab color` 打开、五部位颜色（瞳孔/虹膜/主要颜色/次要颜色/肉垫）、体型三档 75%/100%/125%（缩放与生命值）
- 爪棘果（合并移植合金爪尖 + 魔法肉球）：食物物品与贴图（暂用 mango.png）、状态切换与同步、全部合并效果、人类 / 化形 / 兽形爪尖与肉垫渲染（含第一人称手臂与兽身）
- “灵”实体（`win_beings:spirit`）：类似原版经验球，拾取增加修为（受修炼资格与缚灵项圈约束），含客户端渲染与贴图；自然生成来源未接入
- 生灵之瓶（`win_beings:spirit_bottle`）：类附魔之瓶投掷物，命中生成 1~10 点灵实体；8 迷失的残魂 + 玻璃瓶合成
- 捕兽夹（`win_beings:bear_trap`，移植自 Trapcraft 并改造）：方块 + 方块实体 + 玩家限制事件；困住所有生物与兽形非人类玩家（创造/旁观豁免），被困者无法移动/攻击，每 2 秒受 1 点伤害；普通捕兽夹不限制破坏与放置；挖掘属性对齐铁栅栏；配方为第一排左右两个铁粒、第二排三个铁锭
- 诅咒捕兽夹（`win_beings:cursed_bear_trap`）：继承普通捕兽夹的困住与伤害，额外封锁被困玩家的破坏/放置方块与灵力使用（`BearTrapEvents.isSpiritRestricted`，`AbilityService.activate` 提示 `message.win_beings.spirit.cursed_trap`、`tryOffsetDurabilityLoss` 与 `SpiritMana.consume` 返回失败）并施加失明效果；配方为同一行内普通捕兽夹居中、诅咒精华居两侧
- 流浪猎人（`win_beings:wandering_trapper`，移植自 WanderingTrapper 并改造）：中立可交易生物（继承 `AbstractVillager`，弓箭远程攻击怪物）；对智力 ≤ 原始的兽形非人类玩家只抱起不攻击，5 秒内挣扎失败则戴上驯服项圈（头盔槽；装有 Curios 时额外在项链饰品槽戴上兽性颈托）并拴在猎人身上；含刷怪蛋、自然生成（寒冷群系定时）与挣扎 HUD（参考 Changed）
- 兽性颈托（`win_beings:feral_neck_support`，移植自 ssc-extras）：自带绑定诅咒的颈部饰品（Curios 项链槽/头盔槽），佩戴时锁定头部俯仰（四足姿态朝前 ±45°、直立朝上 ±45°），配方以诅咒精华替代月尘基质
- 内容 4 灵力能力系统（第一批）：灵力能力数据与同步、按阶段/智力里程碑随机获取、御灵元素随机两个子能力、独占比互斥、`R` 键快捷施放与灵力消耗/冷却、`/wab ability` 命令、审视界面“灵力系”展示；已实装 10 个能力（滋养、速掘、焰刃、巨力、治愈、豪夺、雾隐、寒流、韧化、清洗）

未完成 / 占位：
- 内容 4 灵力能力系统：其余 22 个能力（御金/锐锋/涡流、缠根/入木、凝冰、吐息/腾火、御土/石甲、仿生/手作/灵傀、塑造/灌灵、洞察/控心、传送/领域/乾坤/吞噬/眷灵）尚未实装；灵力飞行待做
- 人类从平凡进入初心目前仅命令/后续触发
- 低智乱码为 `§k` 闪烁样式（含告示牌），静态乱码字体层未移植
- 外观颜色叠加层：六个部位全部接入渲染。主要/次要/第三颜色使用细节贴图（`fox_layer_color_first/second/third.png`，每像素 = 原蒙版颜色 / 该层基准色，保留蒙版明度与饱和度基值，渲染时乘所选颜色）；瞳孔/虹膜/肉垫为白色蒙版
- 种族选择界面目前只有人类与狐两种

## 6. 常用验证方式（仅在用户要求时执行）

```bash
./gradlew compileJava          # 仅编译校验
./gradlew runClient            # 启动开发客户端（常驻窗口，需后台运行）
```

- 运行日志：`run/logs/latest.log`（中文内容用 `grep -a`）
- 进游戏后验证：首次进世界背包获得述灵 → 右键/Y 打开界面/种族选择 → 选择后查看述灵属性栏与审视界面
