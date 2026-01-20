<template>
  <ion-page>
    <ion-content class="login-content">
      <div class="login-container">
        <div class="logo-section">
          
          <div class="logo">
            <img src="@/picture/yiyuanlogo.png" alt="舟山医院" class="hospital-logo" />
          </div>
        </div>
        <div class="login-buttons">
          <ion-button class="login-btn alipay-btn" @click="handleAlipayLogin" expand="block">
            <img src="@/picture/支付宝.png" alt="支付宝" class="btn-icon" />
            <span class="btn-text">支付宝一键登录</span>
          </ion-button>
          <ion-button class="login-btn wechat-btn" @click="handleWechatLogin" expand="block">
            <img src="@/picture/weixin.png" alt="微信" class="btn-icon" />
            <span class="btn-text">微信一键登录</span>
          </ion-button>
        </div>
        <div class="agreement-section">
          <ion-checkbox v-model="agreementChecked" class="agreement-checkbox"></ion-checkbox>
          <span class="agreement-text">
            已阅读并同意
            <a href="#" class="agreement-link">《用户隐私政策》</a>、
            <a href="#" class="agreement-link">《用户服务协议》</a>、
            <a href="#" class="agreement-link">《知情同意书》</a>
          </span>
        </div>
      </div>
    </ion-content>
  </ion-page>
</template>

<script setup lang="ts">
import { ref } from "vue"
import { IonPage, IonContent, IonButton, IonCheckbox } from "@ionic/vue"
import { useRouter } from "vue-router"

const router = useRouter()
const agreementChecked = ref(false)

const handleAlipayLogin = () => {
  if (!agreementChecked.value) {
    alert("请先同意用户协议")
    return
  }
  router.push("/realname")
}

const handleWechatLogin = () => {
  if (!agreementChecked.value) {
    alert("请先同意用户协议")
    return
  }
  router.push("/realname")
}
</script>

<style scoped>
.login-content {
  --background: #ffffff;
}

.login-container {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  min-height: 100vh;
  padding: 20px;
  border: 2px solid #1e3a8a;
  border-radius: 10px;
  margin: 10px;
  background: #ffffff;
}

.logo-section {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 30px;
  margin-bottom: 60px;
}



.logo {
  width: 250px;
  height: 180px;
}

.hospital-logo {
  width: 100%;
  height: 100%;
  object-fit: contain;
}

.login-buttons {
  width: 100%;
  max-width: 300px;
  margin-bottom: 40px;
}

.login-btn {
  margin-bottom: 15px;
  height: 50px;
  border-radius: 8px;
  font-size: 16px;
  font-weight: 500;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
}

.alipay-btn {
  --background: #ffffff;
  --color: #000000;
  border: 2px solid #1890ff;
}

.wechat-btn {
  --background: #ffffff;
  --color: #000000;
  border: 2px solid #07c160;
}

.btn-icon {
  width: 24px;
  height: 24px;
}

.btn-text {
  font-size: 16px;
}

.agreement-section {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  max-width: 300px;
}

.agreement-checkbox {
  margin-top: 2px;
}

.agreement-text {
  font-size: 14px;
  color: #333333;
  line-height: 1.4;
}

.agreement-link {
  color: #1890ff;
  text-decoration: none;
}

.agreement-link:hover {
  text-decoration: underline;
}
</style>

