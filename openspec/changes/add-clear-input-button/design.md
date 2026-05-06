## Context

当前 Ping 测试和 Traceroute 测试页面使用 Material Design 的 TextInputLayout 作为输入框。用户需要手动删除或长按清空已输入的文本内容。通过添加清空按钮，可以提升用户体验。

项目使用 Material Components 库，TextInputLayout 原生支持清空按钮功能。

## Goals / Non-Goals

**Goals:**
- 在 Ping 测试页面的目标地址输入框添加一键清空功能
- 在 Traceroute 测试页面的目标地址输入框添加一键清空功能
- 当用户有输入内容时显示清空按钮（X 图标）
- 当输入框为空时自动隐藏清空按钮
- 点击清空按钮立即清除输入框内容

**Non-Goals:**
- 不修改 ViewModel 或业务逻辑层
- 不改变输入框的其他行为（如验证、提示等）
- 不添加额外的动画效果

## Decisions

### 1. 使用 Material Design 原生清空图标功能

**决策**: 使用 TextInputLayout 的 `endIconMode="clear_text"` 属性实现清空按钮

**理由**:
- Material Components 库原生支持，无需自定义布局
- 自动处理显示/隐藏逻辑（有内容时显示，无内容时隐藏）
- 自动处理清空逻辑，无需手动设置点击监听器
- 保持与 Material Design 规范一致的外观和行为

**替代方案考虑**:
- **自定义 X 按钮**: 需要在布局中添加 ImageButton，并手动控制显示/隐藏逻辑，代码复杂度更高
- **在右侧添加 Icon**: 需处理图标点击事件和输入框 padding，实现较繁琐

### 2. 修改布局文件而非代码

**决策**: 直接在 XML 布局文件中为 TextInputLayout 添加 `app:endIconMode="clear_text"` 属性

**理由**:
- 声明式 UI 定义，更清晰易懂
- 不需要修改 Kotlin/Java 代码
- 维护成本低，后续调整方便

## Risks / Trade-offs

**[Risk] 清空按钮可能遮挡右侧内容** → **Mitigation**: TextInputLayout 会自动调整 padding，确保文本不会被遮挡。Material Design 已处理此问题。

**[Risk] 用户可能误触清空按钮** → **Mitigation**: 这是预期行为，清空按钮就是为了让用户快速清除内容。如果用户误触，可以重新输入。

**[Risk] 与现有样式冲突** → **Mitigation**: `endIconMode="clear_text"` 是标准 Material Design 功能，与现有的 `Widget.MaterialComponents.TextInputLayout.OutlinedBox` 样式兼容。
