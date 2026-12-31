# EMIBackpacked

> 把 Backpacked 背包无缝接入 EMI：独立“背包”侧栏页 + 快捷存入/取出。
> Seamlessly integrate Backpacked backpacks into EMI: a dedicated "Backpack" sidebar page plus fast deposit/withdraw.

**支持环境 / Supported on:** Minecraft 1.21.1 · NeoForge 21.1.x · Java 21

---

## 简介 / Introduction

**中文**：EMIBackpacked 是一个面向 NeoForge 1.21.1 的客户端 + 服务端模组。它把你**所有已装备的 Backpacked 背包**接入 EMI（Emi 物品管理器）：侧边栏新增一个独立的“背包”页，按每个背包的原生网格分页展示内容；同时把背包物品并入 EMI 的“有效玩家库存”，让 配方填充判定把背包当作真实库存来源。

**English**: EMIBackpacked is a client+server mod for NeoForge 1.21.1. It connects every Backpacked backpack you have equipped into EMI: a dedicated "Backpack" sidebar page paginates each backpack's native grid, while all backpack contents are merged into EMI's effective player inventory so recipe-fill checks treat backpacks as a real source of items.

---

## 功能特性 / Features

### 背包侧栏页 / Backpack Sidebar Page

- **中文**
  - 复用 EMI 空侧栏位，新增独立“背包”页；无装备背包时自动隐藏。
  - **正常模式**：每页严格显示一个背包的完整网格；锁定槽位显示 Backpacked 锁图标、不可点击。
  - **聚合模式**：把所有背包内容按物品聚合、数量求和，并按 EMI 索引排序，一键切换；聚合格按单槽语义处理（禁用拖拽），光标持物点击空白可归还背包。
- **English**
  - A dedicated "Backpack" page built on EMI's empty sidebar slot; the page hides automatically when no backpack is equipped.
  - **Normal mode**: each page shows exactly one backpack as its full grid; locked slots render Backpacked's lock icon and cannot be clicked.
  - **Aggregate mode**: collapses all backpack contents by item with summed quantities, ordered by EMI index, switchable with one click; aggregate cells follow single-slot semantics (no drag), and clicking empty space with an item on the cursor returns it to the backpack.

### 分页滚轮 / Wheel Pagination

- **中文**
  - 在 Backpacked 背包 GUI 内、无弹窗且悬停空格或非槽位区域时，上滚切到上一背包、下滚切到下一背包；悬停有物品槽位、GUI 外、页边界不翻页，鼠标位置在翻页后恢复。
  - EMI 背包侧栏内普通滚轮只翻页；`Shift + 滚轮` 仅在非空物品格移动物品，空格或占位格仍可翻页。
  - EMI 固定信息背包子面板有独立页首：至少 3 列时显示上一页、模式切换、下一页和页码；1～2 列时只显示居中的模式按钮，仍可用滚轮翻页。模式切换与主背包标签全局同步。
  - 固定信息子面板滚轮只翻鼠标悬停的子面板并循环，不改变主侧栏页或已装备背包页；最后主动翻页或点击的 SLOT 子面板决定 Shift+B 的目标背包。
  - 背包 GUI 翻页冷却由 `navigationCooldownMs` 配置；不提供 Z/C 翻页键。
- **English**
  - Inside the Backpacked backpack GUI, with no popup open and over an empty slot or non-slot area, scroll up/down to select the previous/next equipped backpack; occupied slots, positions outside the GUI, and page boundaries do not navigate, and the mouse position is restored afterward.
  - In the EMI backpack sidebar, the plain wheel only turns pages; Shift + wheel moves items only over non-empty cells, while empty cells and placeholders still turn pages.
  - Pinned backpack subpanels have their own header: with at least 3 columns it shows previous, mode toggle, next, and the page number; with 1–2 columns only the centered mode toggle remains, with wheel pagination still available. Mode changes stay synchronized with the main backpack tab.
  - Each pinned subpanel keeps an independent page; the wheel scrolls only the hovered subpanel with wraparound. The last SLOT subpanel actively paged or clicked determines the Shift+B deposit target.
  - Backpack GUI navigation cooldown is controlled by `navigationCooldownMs`; no Z/C navigation keys are added.

### 搜索 / EMI Search

- **中文**
  - 在 EMI 搜索框输入关键字时，背包页自动切换为**所有已装备背包**的搜索结果：按物品聚合、按 EMI 索引排序、按关键字过滤。
  - 搜索结果沿用完整交互（左/右取、Shift+左快捷转移、Shift+滚轮、Q/Ctrl+Q、1-9/F 等），并把光标持物点击侧边栏空白处作为“归还”手势（左键整组、右键 1 个），防止物品被误丢。
  - 清空搜索框后回落正常/聚合模式。
- **English**
  - Typing in the EMI search box switches the backpack page to filtered results from **all equipped backpacks**: merged by item, ordered by EMI index, filtered by the query.
  - Search results keep the full interaction set (left/right pickup, Shift+left quick-move, Shift+wheel, Q/Ctrl+Q, 1-9/F, …), and clicking empty sidebar space with an item on the cursor returns it (left: whole stack, right: one item) instead of dropping it.
  - Clearing the search box falls back to normal/aggregate mode.

### 与 EMI 深度融合 / Deep EMI Integration

- **中文**
  - 所有已装备背包并入 EMI 有效玩家库存：配方可用性判定生效。
  - 配方自动填充可直接把背包当作额外输入源消耗物品。
- **English**
  - All equipped backpacks are merged into EMI's effective player inventory, so recipe availability checks take effect.
  - Recipe auto-fill can directly consume items from backpacks as an extra input source.

### 交互 / Interactions

- **中文**
  - **左键**：把背包页悬停槽位整组抬到光标（异类可放时交换）。
  - **右键**：半数抬到光标（或放 1 个）。
  - **左键双击**：收集同类到光标（最多一叠）。
  - **Shift + 左键**：整组快捷转移到玩家主物品栏（9-35 优先）；按住滑过可批量转移。
  - **Shift + 左键双击**：批量快捷转移同类。
  - **左键持物拖拽**：把光标物品平均分配到拖过的格子。
  - **右键持物拖拽**：每个格子放 1 个。
  - **普通滚轮**：在 EMI 背包侧栏翻页，包括悬停有物品格时。
  - **Shift + 滚轮**：悬停有物品格时，下滚推入玩家物品栏、上滚拉出；不触发翻页。
  - **Q / Ctrl+Q**：丢 1 个 / 丢一叠。
  - **数字键 1-9 / F（及鼠标侧键）**：与快捷栏 / 副手交换。
  - **Shift + B + 左键**：把**任意界面**（玩家背包、箱子等容器）悬停槽位物品存入当前背包页；按住滑动可连续存入。
- **English**
  - **Left-click**: pick up the whole stack onto the cursor (swaps when a different, placeable item is carried).
  - **Right-click**: pick up half the stack (or place one item).
  - **Double left-click**: collect all matching items onto the cursor (up to one stack).
  - **Shift + left-click**: quick-move the whole stack into the player's main inventory (slots 9-35 first); hold and slide to batch-move.
  - **Shift + double left-click**: batch quick-move all matching items.
  - **Left-click drag with an item**: distribute the carried stack evenly across the dragged cells.
  - **Right-click drag with an item**: place one item per dragged cell.
  - **Mouse wheel**: turn pages in the EMI backpack sidebar, including over non-empty cells.
  - **Shift + mouse wheel**: over a non-empty cell, scroll down pushes into the player's inventory and scroll up pulls out, without turning the page.
  - **Q / Ctrl+Q**: drop one item / drop a whole stack.
  - **Number keys 1-9 / F (and mouse side buttons)**: swap with the hotbar / offhand.
  - **Shift + B + left-click**: deposit the hovered slot's item into the current backpack page from any screen (player inventory, chests, other containers); hold and slide to deposit continuously.

---

## 兼容与依赖 / Compatibility & Dependencies

| 项 Item | 值 Value |
|---|---|
| Minecraft | 1.21.1 |
| NeoForge | 21.1.x（NeoForge 21.1.248 构建） |
| Java | 21 |
| EMI（客户端依赖） | 1.1.24 |
| Backpacked | 3.0.5 |
| Framework | 0.13.11（Backpacked 的运行时依赖） |

> **中文**：EMI 与 Backpacked 均为硬依赖。
> **English**: EMI and Backpacked are hard dependencies.

---

## 配置 / Configuration

通过游戏内 NeoForge 配置界面或配置文件 `config/emibackpacked-common.toml` 调整：

| 配置项 Option | 默认 Default | 说明 Description |
|---|---|---|
| `enableIntegration` | `true` | 总开关：是否启用 EMI 背包集成 / Master switch for the EMI backpack integration. |
| `debugLog` | `false` | 调试日志：记录快照与转移调试信息 / Log snapshot and transfer debug info. |
| `navigationCooldownMs` | `100` | 背包 GUI 滚轮翻页冷却，范围 1–1000 ms / Backpack GUI wheel-navigation cooldown, 1–1000 ms. |

---

## 许可 / License

**中文**：本项目以 MIT License 开源（详见根目录 `LICENSE` 文件），允许自由使用、修改与再分发，保留版权声明即可。
**English**: This project is licensed under the MIT License — see the `LICENSE` file in the repository root. You are free to use, modify and redistribute it, provided the copyright notice is retained.
