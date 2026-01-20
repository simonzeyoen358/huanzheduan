<template>
  <ion-page>
    <ion-content class="realname-content">
      <div class="realname-container">
        <div class="header-section">
          <ion-button fill="clear" class="back-btn" @click="goBack">
            <img src="@/picture/returnjiantou.png" alt="返回" class="back-icon" />
          </ion-button>
          <div class="logo-section">
            <div class="hospital-logo-container">
              <img src="@/picture/yiyuanlogo.png" alt="医院标志" class="hospital-logo" />
            </div>
          </div>
        </div>
        <div class="title-section">
          <h1 class="page-title">请完善您的实名信息</h1>
          <p class="page-description">
            以下实名信息仅用于为您提供的挂号、体检和药学服务，具体说明请阅读
            <a href="#" class="privacy-link">《隐私政策》</a>
          </p>
        </div>
        <div class="form-section">
          <div class="form-item">
            <label class="form-label">证件类型</label>
            <ion-select v-model="formData.idType" placeholder="请选择证件类型" class="form-select">
              <ion-select-option v-for="type in idTypes" :key="type" :value="type">{{ type }}</ion-select-option>
            </ion-select>
          </div>
          <div class="form-item">
            <label class="form-label">证件号码</label>
            <ion-input v-model="formData.idNumber" placeholder="请输入证件号码，英文须大写" class="form-input"></ion-input>
          </div>
          <div class="form-item">
            <label class="form-label">真实姓名</label>
            <ion-input v-model="formData.realName" placeholder="请输入与证件一致的真实姓名" class="form-input"></ion-input>
          </div>
          <div class="form-item">
            <label class="form-label">民族</label>
            <ion-select v-model="formData.ethnicity" placeholder="请选民族" class="form-select">
              <ion-select-option v-for="ethnicity in ethnicities" :key="ethnicity" :value="ethnicity">{{ ethnicity }}</ion-select-option>
            </ion-select>
          </div>
          <div class="form-item">
            <label class="form-label">手机号</label>
            <ion-input v-model="formData.mobile" placeholder="请输入手机号" type="tel" class="form-input"></ion-input>
          </div>
          <div class="form-item">
            <label class="form-label">验证码</label>
            <div class="verification-wrapper">
              <ion-input v-model="formData.verificationCode" placeholder="请输入短信验证码" class="form-input verification-input"></ion-input>
              <ion-button class="get-code-btn" @click="getVerificationCode">获取验证码</ion-button>
            </div>
          </div>
        </div>
        <div class="submit-section">
          <ion-button class="submit-btn" expand="block" @click="submitForm">登录并注册</ion-button>
        </div>
      </div>
    </ion-content>
  </ion-page>
</template>

<script setup lang="ts">
import { ref, reactive } from "vue"
import { IonPage, IonContent, IonButton, IonInput, IonSelect, IonSelectOption } from "@ionic/vue"
import { useRouter } from "vue-router"
import { userDataService } from "@/services/userDataService"

const router = useRouter()

// 证件类型选项
const idTypes = ref([
  '身份证',
  '中国护照',
  '台湾居民来往大陆通行证',
  '港澳居民来往内地通行证',
  '外国人永久居留身份证',
  '外国护照',
  '港澳台居住证'
])

// 56个民族选项
const ethnicities = ref([
  '汉族', '蒙古族', '回族', '藏族', '维吾尔族', '苗族', '彝族', '壮族', '布依族', '朝鲜族',
  '满族', '侗族', '瑶族', '白族', '土家族', '哈尼族', '哈萨克族', '傣族', '黎族', '傈僳族',
  '佤族', '畲族', '高山族', '拉祜族', '水族', '东乡族', '纳西族', '景颇族', '柯尔克孜族', '土族',
  '达斡尔族', '仫佬族', '羌族', '布朗族', '撒拉族', '毛南族', '仡佬族', '锡伯族', '阿昌族', '普米族',
  '塔吉克族', '怒族', '乌孜别克族', '俄罗斯族', '鄂温克族', '德昂族', '保安族', '裕固族', '京族', '塔塔尔族',
  '独龙族', '鄂伦春族', '赫哲族', '门巴族', '珞巴族', '基诺族'
])

const formData = reactive({
  idType: '',
  idNumber: '',
  realName: '',
  ethnicity: '',
  mobile: '',
  verificationCode: ''
})

const getVerificationCode = () => {
  if (!formData.mobile) {
    alert('请先输入手机号')
    return
  }
  console.log('发送验证码到:', formData.mobile)
  alert('验证码已发送')
}

const submitForm = () => {
  // 表单验证
  if (!formData.idType) {
    alert('请选择证件类型')
    return
  }
  if (!formData.idNumber) {
    alert('请输入证件号码')
    return
  }
  if (!formData.realName) {
    alert('请输入真实姓名')
    return
  }
  if (!formData.ethnicity) {
    alert('请选择民族')
    return
  }
  if (!formData.mobile) {
    alert('请输入手机号')
    return
  }
  if (!formData.verificationCode) {
    alert('请输入验证码')
    return
  }
  
  try {
    // 更新用户数据服务中的实名认证信息
    userDataService.updateRealNameInfo({
      realName: formData.realName,
      idType: formData.idType,
      idNumber: formData.idNumber,
      ethnicity: formData.ethnicity,
      mobile: formData.mobile
    })
    
    console.log('实名信息提交成功:', formData)
    alert('实名信息提交成功！')
    
    // 跳转到问卷页面
    router.push('/questionnaire')
  } catch (error) {
    console.error('实名认证失败:', error)
    alert('实名认证失败，请重试')
  }
}

const goBack = () => {
  router.back()
}
</script>

<style scoped>
/* 页面整体样式 - 严格按照指定颜色参数 */
.realname-content {
  --background: linear-gradient(180deg, #DBEAFF 0%, #FFFFFF 100%);
  min-height: 100vh;
}

.realname-container {
  padding: 0;
  min-height: 100vh;
  position: relative;
}

/* 头部区域 */
.header-section {
  position: relative;
  padding: 20px 20px 0;
  background: linear-gradient(135deg, #DBEAFF 0%, rgba(219, 234, 255, 0.8) 100%);
  border-radius: 0 0 24px 24px;
  box-shadow: 0 4px 20px rgba(41, 121, 255, 0.1);
}

.back-btn {
  --color: #2979FF;
  --background: transparent;
  --box-shadow: none;
  margin: 0;
  padding: 8px;
  position: absolute;
  top: 20px;
  left: 20px;
  z-index: 10;
}

.back-icon {
  width: 20px;
  height: 20px;
  filter: brightness(0) saturate(100%) invert(35%) sepia(100%) saturate(1000%) hue-rotate(220deg) brightness(1.1) contrast(1.2);
}

.logo-section {
  display: flex;
  justify-content: center;
  align-items: center;
  padding: 40px 0 30px;
  margin-top: 20px;
}

.hospital-logo-container {
  display: flex;
  justify-content: center;
  align-items: center;
}

.hospital-logo {
  height: 60px;
  width: auto;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

/* 标题区域 - 严格按照指定颜色 */
.title-section {
  padding: 30px 20px 20px;
  text-align: center;
}

.page-title {
  font-size: 28px;
  font-weight: 700;
  color: #333333;
  margin: 0 0 16px 0;
  line-height: 1.3;
  letter-spacing: 0.5px;
}

.page-description {
  font-size: 14px;
  color: #556C8A;
  line-height: 1.6;
  margin: 0;
  max-width: 320px;
  margin: 0 auto;
}

.privacy-link {
  color: #2979FF;
  text-decoration: none;
  font-weight: 500;
  transition: all 0.3s ease;
}

.privacy-link:hover {
  color: #1E88E5;
  text-decoration: underline;
}

/* 表单区域 */
.form-section {
  padding: 0 20px 20px;
  max-width: 400px;
  margin: 0 auto;
}

.form-item {
  margin-bottom: 24px;
}

.form-label {
  display: block;
  font-size: 16px;
  font-weight: 600;
  color: #333333;
  margin-bottom: 8px;
  letter-spacing: 0.3px;
}

/* 输入框样式 - 严格按照指定颜色 */
.form-input {
  --background: #FFFFFF;
  --color: #333333;
  --placeholder-color: #556C8A;
  --border-radius: 12px;
  --border-width: 2px;
  --border-color: #E3F2FD;
  --border-style: solid;
  --padding-start: 16px;
  --padding-end: 16px;
  --padding-top: 14px;
  --padding-bottom: 14px;
  --box-shadow: 0 2px 8px rgba(41, 121, 255, 0.08);
  font-size: 16px;
  transition: all 0.3s ease;
}

.form-input:focus {
  --border-color: #2979FF;
  --box-shadow: 0 4px 16px rgba(41, 121, 255, 0.15);
}

/* 选择框样式 - 严格按照指定颜色 */
.form-select {
  --background: #FFFFFF;
  --color: #333333;
  --placeholder-color: #556C8A;
  --border-radius: 12px;
  --border-width: 2px;
  --border-color: #E3F2FD;
  --border-style: solid;
  --padding-start: 16px;
  --padding-end: 16px;
  --padding-top: 14px;
  --padding-bottom: 14px;
  --box-shadow: 0 2px 8px rgba(41, 121, 255, 0.08);
  font-size: 16px;
  transition: all 0.3s ease;
  color: #333333; /* 确保默认文本颜色 */
}

.form-select:focus {
  --border-color: #2979FF;
  --box-shadow: 0 4px 16px rgba(41, 121, 255, 0.15);
}

/* 确保选择框选中选项后文本颜色为黑色 */
.form-select::part(text) {
  color: #000000 !important;
}

.form-select::part(text-inner) {
  color: #000000 !important;
}

/* 验证码区域 */
.verification-wrapper {
  display: flex;
  gap: 12px;
  align-items: flex-end;
}

.verification-input {
  flex: 1;
}

.get-code-btn {
  --background: transparent;
  --color: #2979FF;
  --border-radius: 12px;
  --border-width: 2px;
  --border-color: #2979FF;
  --border-style: solid;
  --padding-start: 20px;
  --padding-end: 20px;
  --padding-top: 14px;
  --padding-bottom: 14px;
  --box-shadow: 0 2px 8px rgba(41, 121, 255, 0.1);
  font-size: 14px;
  font-weight: 600;
  white-space: nowrap;
  transition: all 0.3s ease;
  min-width: 100px;
}

.get-code-btn:hover {
  --background: #2979FF;
  --color: #FFFFFF;
  --box-shadow: 0 4px 16px rgba(41, 121, 255, 0.25);
}

/* 提交按钮区域 - 严格按照指定颜色 */
.submit-section {
  padding: 20px 20px 40px;
  max-width: 400px;
  margin: 0 auto;
}

.submit-btn {
  --background: linear-gradient(135deg, #2979FF 0%, #1E88E5 100%);
  --color: #FFFFFF;
  --border-radius: 16px;
  --box-shadow: 0 6px 20px rgba(41, 121, 255, 0.3);
  --padding-top: 16px;
  --padding-bottom: 16px;
  font-size: 18px;
  font-weight: 700;
  letter-spacing: 0.5px;
  transition: all 0.3s ease;
  height: 56px;
}

.submit-btn:hover {
  --box-shadow: 0 8px 24px rgba(41, 121, 255, 0.4);
  transform: translateY(-2px);
}

.submit-btn:active {
  transform: translateY(0);
}

/* 响应式设计 */
@media (max-width: 480px) {
  .realname-container {
    padding: 0;
  }
  
  .header-section {
    padding: 16px 16px 0;
    border-radius: 0 0 20px 20px;
  }
  
  .logo-section {
    padding: 30px 0 20px;
    margin-top: 16px;
  }
  
  .hospital-logo {
    height: 50px;
  }
  
  .title-section {
    padding: 24px 16px 16px;
  }
  
  .page-title {
    font-size: 24px;
  }
  
  .page-description {
    font-size: 13px;
  }
  
  .form-section {
    padding: 0 16px 16px;
  }
  
  .form-item {
    margin-bottom: 20px;
  }
  
  .form-label {
    font-size: 15px;
    margin-bottom: 6px;
  }
  
  .form-input,
  .form-select {
    --padding-start: 14px;
    --padding-end: 14px;
    --padding-top: 12px;
    --padding-bottom: 12px;
    font-size: 15px;
  }
  
  .get-code-btn {
    --padding-start: 16px;
    --padding-end: 16px;
    --padding-top: 12px;
    --padding-bottom: 12px;
    font-size: 13px;
    min-width: 90px;
  }
  
  .submit-section {
    padding: 16px 16px 32px;
  }
  
  .submit-btn {
    font-size: 16px;
    height: 52px;
  }
}

/* 动画效果 */
@keyframes fadeInUp {
  from {
    opacity: 0;
    transform: translateY(30px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.form-item {
  animation: fadeInUp 0.6s ease-out;
  animation-fill-mode: both;
}

.form-item:nth-child(1) { animation-delay: 0.1s; }
.form-item:nth-child(2) { animation-delay: 0.2s; }
.form-item:nth-child(3) { animation-delay: 0.3s; }
.form-item:nth-child(4) { animation-delay: 0.4s; }
.form-item:nth-child(5) { animation-delay: 0.5s; }
.form-item:nth-child(6) { animation-delay: 0.6s; }

/* 滚动条美化 */
.realname-content::-webkit-scrollbar {
  width: 6px;
}

.realname-content::-webkit-scrollbar-track {
  background: #F5F5F5;
  border-radius: 3px;
}

.realname-content::-webkit-scrollbar-thumb {
  background: #2979FF;
  border-radius: 3px;
}

.realname-content::-webkit-scrollbar-thumb:hover {
  background: #1E88E5;
}
</style>
