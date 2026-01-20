<template>
  <ion-page>
    <ion-header class="custom-header">
      <ion-toolbar>
        <ion-title class="header-title">用药咨询</ion-title>
        <ion-buttons slot="end">
          <ion-button fill="clear" class="header-button">
            <ion-icon :icon="folderOutline"></ion-icon>
          </ion-button>
          <ion-button fill="clear" class="header-button">
            <ion-icon :icon="cloudUploadOutline"></ion-icon>
          </ion-button>
          <ion-button fill="clear" class="header-button">
            <ion-icon :icon="ellipsisHorizontalOutline"></ion-icon>
          </ion-button>
        </ion-buttons>
      </ion-toolbar>
    </ion-header>
    
    <ion-content class="page-content">
      <div class="page-container">
        <!-- 页面标题 -->
        <div class="page-header">
          <div class="title-section">
            <h1 class="page-title">提交用药需求</h1>
            <p class="page-subtitle">请描述您的症状，我们将为您匹配合适的医生</p>
          </div>
          <ion-button class="prototype-btn" fill="outline" size="small">表单原型</ion-button>
        </div>

        <!-- 基本信息 -->
        <div class="section-card">
          <div class="section-header">
            <div class="section-icon">
              <ion-icon :icon="folderOutline"></ion-icon>
            </div>
            <h2 class="section-title">基本信息</h2>
          </div>
          
          <div class="form-group">
            <label class="form-label">症状/需求</label>
            <ion-input 
              v-model="formData.symptoms" 
              placeholder="例如:头痛三天、想买布洛芬"
              class="form-input"
            ></ion-input>
          </div>
          
          <div class="form-group">
            <label class="form-label">补充说明</label>
            <ion-textarea 
              v-model="formData.additionalNotes" 
              placeholder="既往史、过敏史、己用药等"
              :rows="3"
              class="form-textarea"
            ></ion-textarea>
          </div>
        </div>

        <!-- 服务方式 -->
        <div class="section-card">
          <div class="section-header">
            <div class="section-icon">
              <ion-icon :icon="cloudUploadOutline"></ion-icon>
            </div>
            <h2 class="section-title">服务方式</h2>
          </div>
          
          <div class="service-method-tabs">
            <button 
              class="tab-button" 
              :class="{ active: serviceMethod === 'system' }"
              @click="serviceMethod = 'system'"
            >
              系统推荐 (默认)
            </button>
            <button 
              class="tab-button" 
              :class="{ active: serviceMethod === 'appoint' }"
              @click="serviceMethod = 'appoint'"
            >
              我指定医生/药师
            </button>
          </div>
          
          <p class="service-description">
            系统会优先匹配历史医生,其次为合作医生;若均无,则进入公共医生池,确保最快响应。
          </p>
          
          <div class="form-group">
            <label class="form-label">选择来源</label>
            <ion-select v-model="selectedSource" class="form-select">
              <ion-select-option value="history">历史就诊医生</ion-select-option>
              <ion-select-option value="cooperative">合作医生</ion-select-option>
              <ion-select-option value="public">公共医生池</ion-select-option>
            </ion-select>
          </div>

          <!-- 医生列表 -->
          <div class="doctor-list" v-if="serviceMethod === 'system'">
            <div class="doctor-card" v-for="doctor in doctorList" :key="doctor.id">
              <div class="doctor-avatar">
                <span class="avatar-text">{{ doctor.name.charAt(0) }}</span>
              </div>
              <div class="doctor-info">
                <div class="doctor-name">{{ doctor.name }}{{ doctor.department }}</div>
                <div class="doctor-detail">{{ doctor.description }}</div>
              </div>
              <div class="doctor-status">
                <span class="status-badge" :class="doctor.status">{{ doctor.statusText }}</span>
              </div>
            </div>
          </div>
        </div>

        <!-- 隐私与知情同意 -->
        <div class="section-card">
          <div class="privacy-agreement">
            <ion-checkbox v-model="agreedToTerms" class="privacy-checkbox"></ion-checkbox>
            <span class="agreement-text">
              我已阅读并同意<ion-button fill="clear" class="agreement-link">《线上用药咨询服务协议》</ion-button>
            </span>
          </div>
        </div>

        <!-- 提交按钮 -->
        <div class="submit-section">
          <ion-button 
            expand="block" 
            class="submit-button"
            @click="submitRequest"
            :disabled="!canSubmit"
          >
            提交
          </ion-button>
          <p class="submit-description">
            提交后将立即进入药师受理;若需处方,系统将自动匹配医生终审。
            <span class="online-status">在线</span>
          </p>
        </div>
      </div>
    </ion-content>
  </ion-page>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue';
import { useRouter } from 'vue-router';
import { 
  IonPage, 
  IonHeader, 
  IonToolbar, 
  IonTitle, 
  IonContent,
  IonButton,
  IonButtons,
  IonIcon,
  IonInput,
  IonTextarea,
  IonSelect,
  IonSelectOption,
  IonCheckbox
} from '@ionic/vue';
import { 
  folderOutline, 
  cloudUploadOutline, 
  ellipsisHorizontalOutline 
} from 'ionicons/icons';

const router = useRouter();
// 表单数据
const formData = ref({
  symptoms: '',
  additionalNotes: ''
});

// 服务方式
const serviceMethod = ref('system');
const selectedSource = ref('history');

// 医生列表
const doctorList = ref([
  {
    id: 1,
    name: '王建国',
    department: '心内科',
    description: '上次处方医生预计响应 ~8分钟',
    status: 'online',
    statusText: '在线'
  },
  {
    id: 2,
    name: '李桐',
    department: '呼吸内科',
    description: '复诊记录预计响应 明日早班',
    status: 'offline',
    statusText: '离线'
  }
]);

// 隐私协议
const agreedToTerms = ref(false);

// 计算属性
const canSubmit = computed(() => {
  return formData.value.symptoms.trim() && agreedToTerms.value;
});

// 提交请求
const submitRequest = () => {
  console.log('提交用药需求:', {
    ...formData.value,
    serviceMethod: serviceMethod.value,
    selectedSource: selectedSource.value
  });
  // TODO: 调用API提交请求
  router.push('/medication-consultation');
};
</script>

<style scoped>
/* Header样式 */
.custom-header {
  --background: #ffffff;
  --border-color: #e0e0e0;
  border-bottom: 1px solid #e0e0e0;
}

.header-title {
  color: #333333;
  font-weight: 600;
  font-size: 18px;
}

.header-button {
  --color: #666666;
  --ripple-color: rgba(102, 102, 102, 0.1);
}

.page-content {
  --background: #f8f9fa;
}

.page-container {
  padding: 16px;
  padding-top: 24px;
  max-width: 600px;
  margin: 0 auto;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 32px;
  background: linear-gradient(135deg, #ffffff, #f8f9fa);
  padding: 24px;
  border-radius: 16px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.05);
}

.title-section {
  flex: 1;
}

.page-title {
  font-size: 28px;
  font-weight: 700;
  color: #2c3e50;
  margin: 0 0 8px 0;
  line-height: 1.2;
}

.page-subtitle {
  font-size: 16px;
  color: #6c757d;
  margin: 0;
  line-height: 1.5;
}

.prototype-btn {
  --color: #007bff;
  --border-color: #007bff;
  font-size: 12px;
  height: 28px;
  margin-left: 16px;
}

.section-card {
  background: white;
  border-radius: 16px;
  padding: 24px;
  margin-bottom: 24px;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.08);
  border: 1px solid #f0f0f0;
}

.section-header {
  display: flex;
  align-items: center;
  margin-bottom: 24px;
}

.section-icon {
  width: 40px;
  height: 40px;
  border-radius: 10px;
  background: linear-gradient(135deg, #007bff, #0056b3);
  display: flex;
  align-items: center;
  justify-content: center;
  margin-right: 16px;
  color: white;
  font-size: 20px;
}

.section-title {
  font-size: 20px;
  font-weight: 600;
  color: #2c3e50;
  margin: 0;
}

.form-group {
  margin-bottom: 24px;
}

.form-label {
  display: block;
  font-size: 16px;
  color: #2c3e50;
  margin-bottom: 12px;
  font-weight: 600;
}

.form-input,
.form-textarea {
  --background: white;
  --border-color: #e0e0e0;
  --border-radius: 12px;
  --padding-start: 16px;
  --padding-end: 16px;
  --padding-top: 16px;
  --padding-bottom: 16px;
  --color: #2c3e50;
  --placeholder-color: #adb5bd;
  --placeholder-opacity: 1;
  border: 2px solid #e9ecef;
  border-radius: 12px;
  color: #2c3e50;
  font-size: 16px;
  transition: all 0.3s ease;
}

.form-input:focus,
.form-textarea:focus {
  border-color: #007bff;
  box-shadow: 0 0 0 3px rgba(0, 123, 255, 0.1);
}

.form-textarea {
  --min-height: 100px;
}

.form-select {
  --background: white;
  --border-color: #e0e0e0;
  --border-radius: 12px;
  --padding-start: 16px;
  --padding-end: 16px;
  --padding-top: 16px;
  --padding-bottom: 16px;
  --color: #2c3e50;
  border: 2px solid #e9ecef;
  border-radius: 12px;
  font-size: 16px;
}

.service-method-tabs {
  display: flex;
  background: #f8f9fa;
  border-radius: 12px;
  padding: 6px;
  margin-bottom: 20px;
  box-shadow: inset 0 2px 4px rgba(0, 0, 0, 0.06);
}

.tab-button {
  flex: 1;
  padding: 14px 20px;
  border: none;
  background: transparent;
  border-radius: 8px;
  font-size: 15px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.3s ease;
  color: #6c757d;
}

.tab-button.active {
  background: linear-gradient(135deg, #007bff, #0056b3);
  color: white;
  box-shadow: 0 4px 8px rgba(0, 123, 255, 0.3);
}

.tab-button:not(.active):hover {
  background: rgba(0, 123, 255, 0.1);
  color: #007bff;
}

.service-description {
  font-size: 15px;
  color: #495057;
  line-height: 1.6;
  margin-bottom: 24px;
  padding: 16px;
  background: #f8f9fa;
  border-radius: 12px;
  border-left: 4px solid #007bff;
}

.doctor-list {
  margin-top: 20px;
}

.doctor-card {
  display: flex;
  align-items: center;
  padding: 20px;
  background: #f8f9fa;
  border-radius: 16px;
  margin-bottom: 16px;
  transition: all 0.3s ease;
  border: 1px solid #e9ecef;
}

.doctor-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 6px 16px rgba(0, 0, 0, 0.1);
}

.doctor-avatar {
  width: 56px;
  height: 56px;
  border-radius: 50%;
  background: linear-gradient(135deg, #007bff, #0056b3);
  display: flex;
  align-items: center;
  justify-content: center;
  margin-right: 20px;
  box-shadow: 0 4px 8px rgba(0, 123, 255, 0.3);
}

.avatar-text {
  color: white;
  font-size: 20px;
  font-weight: 700;
}

.doctor-info {
  flex: 1;
}

.doctor-name {
  font-size: 18px;
  font-weight: 600;
  color: #2c3e50;
  margin-bottom: 6px;
}

.doctor-detail {
  font-size: 15px;
  color: #6c757d;
  line-height: 1.4;
}

.doctor-status {
  margin-left: 16px;
}

.status-badge {
  padding: 6px 16px;
  border-radius: 20px;
  font-size: 13px;
  font-weight: 600;
}

.status-badge.online {
  background: #d4edda;
  color: #155724;
}

.status-badge.offline {
  background: #f8d7da;
  color: #721c24;
}

.privacy-agreement {
  display: flex;
  align-items: flex-start;
  gap: 16px;
  padding: 20px;
  background: #f8f9fa;
  border-radius: 12px;
}

.privacy-checkbox {
  margin-top: 4px;
  --size: 20px;
}

.agreement-text {
  font-size: 15px;
  color: #495057;
  line-height: 1.6;
}

.agreement-link {
  --color: #007bff;
  font-size: 15px;
  text-decoration: underline;
  margin: 0;
  padding: 0;
  height: auto;
  font-weight: 600;
}

.submit-section {
  margin-top: 32px;
  margin-bottom: 40px;
}

.submit-button {
  --background: linear-gradient(135deg, #007bff, #0056b3);
  --color: white;
  --border-radius: 16px;
  height: 56px;
  font-size: 18px;
  font-weight: 600;
  margin-bottom: 16px;
  box-shadow: 0 8px 16px rgba(0, 123, 255, 0.3);
  transition: all 0.3s ease;
}

.submit-button:hover {
  transform: translateY(-2px);
  box-shadow: 0 12px 20px rgba(0, 123, 255, 0.4);
}

.submit-description {
  font-size: 15px;
  color: #6c757d;
  text-align: center;
  margin: 0;
  line-height: 1.5;
}

.online-status {
  color: #28a745;
  font-weight: 600;
}

/* 响应式设计 */
@media (max-width: 768px) {
  .page-container {
    padding: 12px;
    padding-top: 20px;
  }
  
  .page-header {
    flex-direction: column;
    padding: 20px;
  }
  
  .title-section {
    margin-bottom: 16px;
  }
  
  .prototype-btn {
    margin-left: 0;
    align-self: flex-start;
  }
  
  .page-title {
    font-size: 24px;
  }
  
  .page-subtitle {
    font-size: 15px;
  }
  
  .section-card {
    padding: 20px;
    margin-bottom: 20px;
  }
  
  .section-title {
    font-size: 18px;
  }
  
  .form-label {
    font-size: 15px;
  }
  
  .tab-button {
    padding: 12px 16px;
    font-size: 14px;
  }
  
  .doctor-card {
    padding: 16px;
  }
  
  .doctor-avatar {
    width: 48px;
    height: 48px;
  }
  
  .avatar-text {
    font-size: 18px;
  }
  
  .doctor-name {
    font-size: 16px;
  }
  
  .doctor-detail {
    font-size: 14px;
  }
  
  .submit-button {
    height: 50px;
    font-size: 16px;
  }
}

@media (max-width: 480px) {
  .page-header {
    padding: 16px;
  }
  
  .section-card {
    padding: 16px;
  }
  
  .service-method-tabs {
    padding: 4px;
  }
  
  .tab-button {
    padding: 10px 12px;
    font-size: 13px;
  }
  
  .form-input,
  .form-textarea {
    --padding-start: 14px;
    --padding-end: 14px;
    --padding-top: 14px;
    --padding-bottom: 14px;
  }
}
</style>
