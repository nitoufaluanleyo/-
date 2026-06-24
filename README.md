# 个人日记账 APP

这是一个可用 Android Studio 打开的原生 Android 项目，使用 Java、SQLiteOpenHelper 和 SharedPreferences 实现个人收支日记账。

## 运行方式

1. 用 Android Studio 或 `studio64` 打开当前文件夹：`C:\Users\32114\Desktop\an\APP`。
2. 等待 Gradle 同步完成。
3. 选择模拟器或真机，运行 `app` 模块。

## 主要功能

- 用户注册、登录验证、下次免密码登录。
- 用户名与登录令牌通过 SharedPreferences 轻量化存储，密码以盐值 SHA-256 哈希保存在 SQLite。
- 个人账目类别管理，支持收入/支出类型、颜色、默认类别补齐、列表单击编辑、删除校验。
- 属于当前用户的收支账目管理，支持新增、编辑、删除、日期选择、搜索、收入/支出筛选和总览统计。
- 使用 3 张核心表：`users`、`categories`、`records`，均有主键、字段约束、唯一约束或外键约束。

## 核心页面

- `LoginActivity`：登录、注册、免密登录。
- `MainActivity`：收支总览、账目列表、搜索筛选、菜单跳转。
- `CategoryActivity`：个人类别管理。
- `RecordEditActivity`：账目新增、编辑、删除。

## 默认账号

项目不预置账号。首次运行在登录页输入用户名和密码，点击“注册新用户”即可创建账号并自动生成常用类别。
