import type { CapacitorConfig } from '@capacitor/cli';

const config: CapacitorConfig = {
  appId: 'com.example.patientapp',
  appName: 'PatientApp',
  webDir: 'dist',
  server: {
    androidScheme: 'https',
    // 开发时可以使用 http，生产环境建议使用 https
    // hostname: 'localhost',
    // cleartext: true
  },
  android: {
    allowMixedContent: false,
    captureInput: true,
    webContentsDebuggingEnabled: false, // 生产环境设为 false
    buildOptions: {
      keystorePath: undefined, // 生产环境需要配置
      keystoreAlias: undefined,
      keystoreAliasPassword: undefined,
      keystorePassword: undefined
    }
  },
  plugins: {
    Camera: {
      // 相机插件配置
    },
    SplashScreen: {
      launchShowDuration: 2000,
      launchAutoHide: true,
      backgroundColor: "#DBEAFF",
      androidSplashResourceName: "splash",
      androidScaleType: "CENTER_CROP",
      showSpinner: false,
      splashFullScreen: true,
      splashImmersive: true
    },
    StatusBar: {
      style: 'light',
      backgroundColor: '#2979FF'
    }
  }
};

export default config;
