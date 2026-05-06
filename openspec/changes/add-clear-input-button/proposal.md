## Why

用户在 Ping 测试和 Traceroute 测试页面输入目标地址后，需要手动长按删除或逐个删除字符来清空输入框。添加一键清空按钮可以显著提升用户体验，让用户可以快速清除输入内容并输入新地址。

## What Changes

- 在 Ping 测试页面的目标地址输入框旁边添加清空按钮（X 图标）
- 在 Traceroute 测试页面的目标地址输入框旁边添加清空按钮（X 图标）
- 点击清空按钮时立即清除输入框内容
- 当有输入内容时显示清空按钮，无内容时隐藏

## Capabilities

### New Capabilities

（无新增能力）

### Modified Capabilities

- `ping-test`: 修改 UI，在输入框添加清空按钮功能
- `traceroute-test`: 修改 UI，在输入框添加清空按钮功能

## Impact

- **代码**: `PingTestFragment.kt`、`TracerouteTestFragment.kt`
- **布局**: `fragment_ping_test.xml`、`fragment_traceroute_test.xml`（或对应的布局文件）
- **依赖**: 无新增依赖
