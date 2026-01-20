# Android 移动端适配优化说明

## 优化内容概览

本次优化主要针对 Android 平台的移动端适配进行了全面改进，包括配置优化、样式优化和权限配置。

## 1. Capacitor 配置优化

### 文件：`capacitor.config.ts`

**改进内容：**
- ✅ 添加了 Android 平台特定配置
- ✅ 配置了服务器设置（使用 HTTPS）
- ✅ 添加了相机插件配置
- ✅ 添加了启动屏和状态栏配置（可选，需要安装对应插件）

**关键配置：**
```typescript
android: {
  allowMixedContent: false,        // 禁止混合内容
  captureInput: true,               // 启用输入捕获
  webContentsDebuggingEnabled: false // 生产环境禁用调试
}
```

## 2. 全局样式优化

### 文件：`src/theme/variables.css`

**新增功能：**

#### 2.1 安全区域适配
- ✅ 添加了全局安全区域变量（`--safe-area-inset-*`）
- ✅ 为 `ion-content`、`ion-tab-bar`、`ion-toolbar` 添加了安全区域适配
- ✅ 确保在有刘海屏或底部导航栏的设备上正确显示

#### 2.2 触摸优化
- ✅ 添加了 `touch-action: manipulation` 优化触摸响应
- ✅ 禁用了默认的文本选择（移动端优化）
- ✅ 优化了按钮和卡片的触摸反馈
- ✅ 添加了触摸高亮颜色配置

#### 2.3 移动端渲染优化
- ✅ 防止 iOS Safari 自动调整字体大小
- ✅ 优化了字体渲染（抗锯齿）
- ✅ 禁用了移动端双击缩放
- ✅ 优化了输入框的自动大写和自动纠正

#### 2.4 交互反馈
- ✅ 添加了卡片点击缩放效果
- ✅ 优化了按钮的激活状态
- ✅ 添加了列表项的波纹效果颜色

## 3. Android Manifest 权限配置

### 文件：`android/app/src/main/AndroidManifest.xml`

**新增权限：**

#### 3.1 相机权限
```xml
<uses-permission android:name="android.permission.CAMERA" />
<uses-feature android:name="android.hardware.camera" android:required="false" />
<uses-feature android:name="android.hardware.camera.autofocus" android:required="false" />
```
- 用于拍照功能（MedicationRecordPage 中的相机功能）

#### 3.2 存储权限
```xml
<!-- Android 13+ (API 33+) -->
<uses-permission android:name="android.permission.READ_MEDIA_IMAGES" />
<!-- Android 6-12 (API 23-32) -->
<uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE" android:maxSdkVersion="32" />
<!-- Android 5.1及以下 (API 22及以下) -->
<uses-permission android:name="android.permission.WRITE_EXTERNAL_STORAGE" android:maxSdkVersion="28" />
```
- 用于读取和保存照片
- 根据 Android 版本自动适配权限要求

#### 3.3 网络状态权限
```xml
<uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />
```
- 用于检测网络连接状态

## 4. HTML Meta 标签优化

### 文件：`index.html`

**新增/优化：**
- ✅ 添加了 `shrink-to-fit=no` 防止页面缩放
- ✅ 添加了 Android Chrome 主题色（`theme-color`）
- ✅ 优化了移动端 Web App 配置

## 5. 响应式设计现状

项目中的页面已经实现了完善的响应式设计：

### 断点覆盖
- **桌面端**：`@media (min-width: 1024px)`
- **平板端**：`@media (min-width: 768px) and (max-width: 1023px)`
- **移动端**：`@media (max-width: 767px)`
- **小屏手机**：`@media (max-width: 480px)`
- **超小屏**：`@media (max-width: 360px)` / `@media (max-width: 375px)`

### 已适配页面
- ✅ HomePage.vue
- ✅ MedicationReminderPage.vue
- ✅ HelpOrderPage.vue
- ✅ RationalMedicationPage.vue
- ✅ DrugListPage.vue
- ✅ DrugCategoryPage.vue
- ✅ PrescriptionPage.vue
- ✅ ProfilePage.vue
- ✅ MedicationRecordPage.vue
- ✅ MedicationConsultationPage.vue
- ✅ QuestionnairePage.vue
- ✅ RealnamePage.vue

## 6. Android 平台配置

### 最低 SDK 版本
- **minSdkVersion**: 24 (Android 7.0)
- **targetSdkVersion**: 36 (Android 最新版本)
- **compileSdkVersion**: 36

### 屏幕适配
AndroidManifest.xml 中已配置完整的屏幕适配：
```xml
android:configChanges="orientation|keyboardHidden|keyboard|screenSize|locale|smallestScreenSize|screenLayout|uiMode|navigation|density"
```

## 7. 使用建议

### 7.1 开发环境
1. 运行 `npm run build` 构建项目
2. 运行 `npx cap sync` 同步到 Android 项目
3. 使用 Android Studio 打开 `android/` 目录进行调试

### 7.2 生产环境
1. 在 `capacitor.config.ts` 中设置 `webContentsDebuggingEnabled: false`
2. 配置签名密钥（`buildOptions.keystorePath` 等）
3. 确保使用 HTTPS（`androidScheme: 'https'`）

### 7.3 可选插件安装
如果需要状态栏和启动屏功能，可以安装：
```bash
npm install @capacitor/status-bar @capacitor/splash-screen
```

然后在 `src/main.ts` 中初始化：
```typescript
import { StatusBar, Style } from '@capacitor/status-bar';
import { SplashScreen } from '@capacitor/splash-screen';

// 初始化状态栏
StatusBar.setStyle({ style: Style.Light });
StatusBar.setBackgroundColor({ color: '#2979FF' });

// 隐藏启动屏
SplashScreen.hide();
```

## 8. 测试建议

### 8.1 设备测试
- ✅ 测试不同屏幕尺寸（小屏、中屏、大屏）
- ✅ 测试不同 Android 版本（7.0+）
- ✅ 测试横竖屏切换
- ✅ 测试有刘海屏的设备

### 8.2 功能测试
- ✅ 测试相机功能（拍照、选择照片）
- ✅ 测试触摸交互（按钮、卡片、列表）
- ✅ 测试安全区域适配（底部导航栏、状态栏）
- ✅ 测试网络请求

## 9. 已知限制

1. **iOS 平台**：当前未配置 iOS 平台，如需支持请运行 `npx cap add ios`
2. **状态栏插件**：需要单独安装 `@capacitor/status-bar`
3. **启动屏插件**：需要单独安装 `@capacitor/splash-screen`

## 10. 后续优化建议

1. 考虑添加 PWA 支持（Service Worker、离线缓存）
2. 添加性能监控（如 Firebase Performance）
3. 优化图片加载（懒加载、WebP 格式）
4. 添加错误边界和崩溃报告
5. 考虑添加推送通知功能

---

**优化完成时间**：2024年
**优化范围**：Android 平台移动端适配
**影响文件**：
- `capacitor.config.ts`
- `src/theme/variables.css`
- `android/app/src/main/AndroidManifest.xml`
- `index.html`

