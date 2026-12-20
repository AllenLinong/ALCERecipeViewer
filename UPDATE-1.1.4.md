# 1.1.4 更新说明

## 菜单头颅与自定义皮肤

在 `menu.yml` 和 `recipesmenu.yml` 中，菜单按钮现在可以显示指定玩家的头颅或自定义纹理。把按钮的 `material` 设为 `"PLAYER_HEAD"`，再选择一种皮肤来源。

- **玩家皮肤**用 `skull_owner: "Notch"`，支持玩家名或 UUID。离线玩家的皮肤会异步加载，加载完成后重新打开菜单即可看到。
- **固定纹理**用 `skull-texture`，支持纹理 ID、`textures.minecraft.net` 纹理链接或 `textures` 的 Base64 值。两个字段同时配置时，优先使用有效的固定纹理。

原版生物头颅可直接设置 `material: "CREEPER_HEAD"` 或 `material: "SKELETON_SKULL"`，无需填写皮肤字段。

保存配置后执行 `/alcerecipes reload`，重新打开菜单查看效果。[查看工作台按钮的完整配置示例](README.md#菜单头颅图标)。
