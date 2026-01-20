<template>
  <ion-page>
    <ion-header class="custom-header">
      <ion-toolbar>
        <ion-title class="page-title">我的处方</ion-title>
      </ion-toolbar>
    </ion-header>
    <ion-content class="custom-content">
      <div class="container">
        <!-- 页面说明 -->
        <div class="page-description">
          <h2 class="description-title">我的处方</h2>
          <p class="description-subtitle">查看您的处方记录和药物信息</p>
        </div>

        <!-- 数据统计卡片 -->
        <ion-card class="stats-card">
          <ion-card-content>
            <div class="stats-grid">
              <div class="stat-item">
                <div class="stat-number">{{ prescriptions.length }}</div>
                <div class="stat-label">总处方数</div>
              </div>
              <div class="stat-item">
                <div class="stat-number">{{ activePrescriptions }}</div>
                <div class="stat-label">进行中</div>
              </div>
              <div class="stat-item">
                <div class="stat-number">{{ completedPrescriptions }}</div>
                <div class="stat-label">已完成</div>
              </div>
            </div>
          </ion-card-content>
        </ion-card>

        <!-- 处方列表卡片 -->
        <ion-card class="prescription-card">
          <ion-card-header>
            <ion-card-title class="card-title">处方记录</ion-card-title>
            <ion-card-subtitle class="card-subtitle">点击查看详细信息</ion-card-subtitle>
          </ion-card-header>
          <ion-card-content>
            <div v-if="prescriptions.length === 0" class="empty-state">
              <ion-icon :icon="documentText" class="empty-icon"></ion-icon>
              <p class="empty-title">暂无处方记录</p>
              <p class="empty-desc">您还没有任何处方记录</p>
            </div>
            
            <div v-else class="prescription-list">
              <div 
                v-for="prescription in prescriptions" 
                :key="prescription.id"
                class="prescription-item"
                @click="viewPrescription(prescription)"
              >
                <div class="prescription-header">
                  <div class="prescription-title">{{ prescription.title }}</div>
                  <div class="prescription-status" :class="`status-${prescription.status}`">
                    {{ getStatusText(prescription.status) }}
                  </div>
                </div>
                <div class="prescription-info">
                  <div class="info-item">
                    <ion-icon :icon="calendar" class="info-icon"></ion-icon>
                    <span>{{ prescription.date }}</span>
                  </div>
                  <div class="info-item">
                    <ion-icon :icon="person" class="info-icon"></ion-icon>
                    <span>{{ prescription.doctor }}</span>
                  </div>
                </div>
                <div class="prescription-medicines">
                  <span class="medicine-count">{{ prescription.medicines.length }}种药品</span>
                </div>
              </div>
            </div>
          </ion-card-content>
        </ion-card>

        <!-- 操作按钮 -->
        <div class="action-buttons">
          <ion-button expand="block" class="add-button" @click="showAddModal = true">
            <ion-icon :icon="add" slot="start"></ion-icon>
            添加处方
          </ion-button>
        </div>
      </div>
    </ion-content>

    <!-- 添加处方模态对话框 -->
    <ion-modal :is-open="showAddModal" @did-dismiss="showAddModal = false">
      <ion-header class="modal-header">
        <ion-toolbar>
          <ion-buttons slot="start">
            <ion-button @click="showAddModal = false" class="cancel-button">取消</ion-button>
          </ion-buttons>
          <ion-title class="modal-title">添加新处方</ion-title>
          <ion-buttons slot="end">
            <ion-button @click="savePrescription()" class="save-button">保存</ion-button>
          </ion-buttons>
        </ion-toolbar>
      </ion-header>
      <ion-content class="modal-content">
        <div class="modal-container">
          // 在添加模态框中，为"处方标题"、"医生姓名"和"处方状态"的标签添加特定类名
          
          <!-- 处方标题 -->
          <ion-item lines="full" class="form-item">
            <ion-label position="stacked" class="form-label title-label">处方标题</ion-label>
            <ion-input v-model="newPrescription.title" placeholder="请输入处方标题" class="form-input"></ion-input>
          </ion-item>
          
          <!-- 开方日期 -->
          <ion-item lines="full" class="form-item">
            <ion-label position="stacked" class="form-label date-label">开方日期</ion-label>
            <ion-input v-model="newPrescription.date" placeholder="请输入日期，例如 2024-01-15" class="form-input"></ion-input>
          </ion-item>
          
          <!-- 医生姓名 -->
          <ion-item lines="full" class="form-item">
            <ion-label position="stacked" class="form-label doctor-label">医生姓名</ion-label>
            <ion-input v-model="newPrescription.doctor" placeholder="请输入医生姓名" class="form-input"></ion-input>
          </ion-item>
          
          <!-- 处方状态 -->
          <ion-item lines="full" class="form-item">
            <ion-label position="stacked" class="form-label status-label">处方状态</ion-label>
            <ion-select v-model="newPrescription.status" placeholder="请选择状态" interface="popover" class="form-select">
              <ion-select-option value="active">进行中</ion-select-option>
              <ion-select-option value="completed">已完成</ion-select-option>
              <ion-select-option value="expired">已过期</ion-select-option>
            </ion-select>
          </ion-item>

          <!-- 药品列表 -->
          <div class="medicines-section">
            <div class="section-header">
              <span class="section-title">药品列表</span>
              <ion-button size="small" class="add-medicine-btn" @click="addMedicine">
                <ion-icon :icon="add" slot="start"></ion-icon>
                添加药品
              </ion-button>
            </div>
            <div v-for="(medicine, index) in newPrescription.medicines" :key="index" class="medicine-item">
              <ion-input v-model="newPrescription.medicines[index]" placeholder="药品名称" class="medicine-input"></ion-input>
              <ion-button fill="clear" color="danger" size="small" @click="removeMedicine(index)">
                <ion-icon :icon="trash"></ion-icon>
              </ion-button>
            </div>
          </div>
        </div>
      </ion-content>
    </ion-modal>
  </ion-page>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue';
import { 
  IonPage, 
  IonHeader, 
  IonToolbar, 
  IonTitle, 
  IonContent, 
  IonCard, 
  IonCardHeader, 
  IonCardTitle, 
  IonCardSubtitle,
  IonCardContent,
  IonButton,
  IonIcon,
  IonModal,
  IonItem,
  IonLabel,
  IonInput,
  IonSelect,
  IonSelectOption,
  IonButtons
} from '@ionic/vue';
import { 
  documentText, 
  calendar, 
  person, 
  add,
  trash
} from 'ionicons/icons';

// 模拟处方数据
const prescriptions = ref([
  {
    id: 1,
    title: '感冒用药处方',
    date: '2024-01-15',
    doctor: '李医生',
    status: 'active',
    medicines: ['感冒灵颗粒', '维生素C']
  },
  {
    id: 2,
    title: '高血压用药处方',
    date: '2024-01-10',
    doctor: '王医生',
    status: 'completed',
    medicines: ['降压药A', '降压药B']
  }
]);

// 添加处方模态框控制
const showAddModal = ref(false);

// 新处方数据
const newPrescription = ref({
  title: '',
  date: '',
  doctor: '',
  status: 'active',
  medicines: ['']
});

const activePrescriptions = computed(() => 
  prescriptions.value.filter(p => p.status === 'active').length
);

const completedPrescriptions = computed(() => 
  prescriptions.value.filter(p => p.status === 'completed').length
);

const getStatusText = (status: string) => {
  const statusMap = {
    active: '进行中',
    completed: '已完成',
    expired: '已过期'
  };
  return statusMap[status as keyof typeof statusMap] || '未知';
};

const viewPrescription = (prescription: any) => {
  console.log('查看处方:', prescription);
  alert(`查看处方: ${prescription.title}`);
};

// 添加药品
const addMedicine = () => {
  newPrescription.value.medicines.push('');
};

// 删除药品
const removeMedicine = (index: number) => {
  if (newPrescription.value.medicines.length > 1) {
    newPrescription.value.medicines.splice(index, 1);
  }
};

// 保存处方
const savePrescription = () => {
  // 验证必填字段
  if (!newPrescription.value.title || !newPrescription.value.date || !newPrescription.value.doctor) {
    alert('请填写所有必填字段');
    return;
  }

  // 过滤掉空药品名称
  const validMedicines = newPrescription.value.medicines.filter(med => med.trim() !== '');
  if (validMedicines.length === 0) {
    alert('请至少添加一种药品');
    return;
  }

  // 创建新处方对象
  const newPresc = {
    id: prescriptions.value.length + 1,
    title: newPrescription.value.title.trim(),
    date: newPrescription.value.date.trim(),
    doctor: newPrescription.value.doctor.trim(),
    status: newPrescription.value.status,
    medicines: validMedicines
  };

  // 添加到处方列表
  prescriptions.value.push(newPresc);

  // 重置新处方数据
  newPrescription.value = {
    title: '',
    date: '',
    doctor: '',
    status: 'active',
    medicines: ['']
  };

  // 关闭模态框
  showAddModal.value = false;

  alert('处方添加成功！');
};
</script>

<style scoped>
/* 自定义头部样式 */
.custom-header {
  --background: transparent;
  backdrop-filter: blur(10px);
}

.page-title {
  font-size: 20px;
  font-weight: 600;
  color: #1a1a1a !important;
  text-align: center;
}

/* 内容区域样式 */
.custom-content {
  --background: #FFFFFF !important;
  background-color: #FFFFFF !important;
}

.container {
  padding: 20px 16px;
  min-height: calc(100vh - 56px);
  background-color: #FFFFFF;
}

/* 页面说明样式 */
.page-description {
  text-align: center;
  margin-bottom: 24px;
  padding: 20px 0;
}

.description-title {
  font-size: 24px;
  font-weight: 700;
  color: #1a1a1a;
  margin: 0 0 8px 0;
}

.description-subtitle {
  font-size: 14px;
  color: #4d4d4d;
  margin: 0;
  font-weight: 400;
}

/* 统计卡片样式 */
.stats-card {
  margin-bottom: 20px;
  border-radius: var(--border-radius-large);
  overflow: hidden;
  background: #FFFFFF !important;
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16px;
}

.stat-item {
  text-align: center;
  padding: 16px 8px;
}

.stat-number {
  font-size: 24px;
  font-weight: 700;
  color: #1e88e5;
  margin-bottom: 4px;
}

.stat-label {
  font-size: 12px;
  color: #4d4d4d;
  font-weight: 500;
}

/* 处方卡片样式 */
.prescription-card {
  margin-bottom: 20px;
  border-radius: var(--border-radius-large);
  overflow: hidden;
  background: #FFFFFF !important;
}

.card-title {
  font-size: 18px;
  font-weight: 600;
  color: #1a1a1a;
  margin-bottom: 4px;
}

.card-subtitle {
  font-size: 13px;
  color: #4d4d4d;
  font-weight: 400;
}

/* 空状态样式 */
.empty-state {
  text-align: center;
  padding: 40px 20px;
}

.empty-icon {
  font-size: 48px;
  color: #757575;
  margin-bottom: 16px;
}

.empty-title {
  font-size: 16px;
  font-weight: 600;
  color: #1a1a1a;
  margin: 0 0 8px 0;
}

.empty-desc {
  font-size: 14px;
  color: #4d4d4d;
  margin: 0;
}

/* 处方列表样式 */
.prescription-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.prescription-item {
  background: #FFFFFF !important;
  border: 1px solid #e0e0e0;
  border-radius: var(--border-radius-medium);
  padding: 16px;
  cursor: pointer;
  transition: all 0.3s ease;
}

.prescription-item:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
  border-color: #1565c0;
}

.prescription-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.prescription-title {
  font-size: 18px;
  font-weight: 600;
  color: #1a1a1a;
}

.prescription-status {
  padding: 4px 8px;
  border-radius: 12px;
  font-size: 14px;
  font-weight: 500;
}

.status-active {
  background: rgba(76, 175, 80, 0.1);
  color: #2e7d32;
}

.status-completed {
  background: rgba(33, 150, 243, 0.1);
  color: #1565c0;
}

.status-expired {
  background: rgba(244, 67, 54, 0.1);
  color: #c62828;
}

.prescription-info {
  display: flex;
  gap: 16px;
  margin-bottom: 8px;
}

.info-item {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 15px;
  color: #4d4d4d;
}

.info-icon {
  font-size: 14px;
}

.prescription-medicines {
  font-size: 12px;
  color: #4d4d4d;
}

.medicine-count {
  background: #e3f2fd;
  color: #1565c0;
  padding: 2px 6px;
  border-radius: 8px;
  font-weight: 500;
}

/* 操作按钮样式 */
.action-buttons {
  margin-top: 20px;
}

.add-button {
  --background: #1e88e5;
  --color: #FFFFFF;
  --border-radius: var(--border-radius-medium);
  font-weight: 500;
  font-size: 16px;
  height: 48px;
  transition: all 0.3s ease;
}

.add-button:hover {
  transform: translateY(-2px);
  box-shadow: 0 6px 20px rgba(30, 136, 229, 0.4);
}

/* 模态框样式 */
.modal-header {
  --background: #1e88e5;
}

.modal-title {
  color: #FFFFFF !important;
  font-weight: 600;
  text-align: center;
}

.modal-content {
  --background: #FFFFFF !important;
  background-color: #FFFFFF !important;
}

.modal-container {
  padding: 20px;
  background-color: #FFFFFF !important;
}

.form-item {
  --background: #FFFFFF !important;
  --color: #1a1a1a !important;
  background-color: #FFFFFF !important;
  margin-bottom: 24px; /* 增加底部间距 */
  border-radius: 8px;
  border: 1px solid #e0e0e0;
  --highlight-color-focused: #1e88e5;
  min-height: 72px; /* 增加最小高度 */
  padding: 8px 12px; /* 添加内边距 */
}

.form-label {
  color: #1a1a1a !important;
  font-weight: 500;
  margin-bottom: 8px;
  font-size: 14px;
}

/* 增大处方标题、医生姓名和处方状态的字体大小 */
.date-label,
.title-label,
.doctor-label,
.status-label {
  font-size: 18px !important;
  font-weight: 600 !important;
}

.form-input {
  color: #1a1a1a !important;
  --background: #FFFFFF !important;
  height: 40px; /* 增加输入框高度 */
  font-size: 16px;
}

.form-select {
  color: #1a1a1a !important;
  --background: #FFFFFF !important;
  height: 40px; /* 增加选择框高度 */
  font-size: 16px;
}

/* 药品部分样式 */
.medicines-section {
  margin-top: 20px;
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.section-title {
  font-size: 16px;
  font-weight: 600;
  color: #1e88e5;
}

.add-medicine-btn {
  --background: #1e88e5;
  --color: #FFFFFF;
  --border-radius: 8px;
}

.medicine-item {
  display: flex;
  align-items: center;
  gap: 12px;
  background-color: #FFFFFF !important;
  padding: 12px;
  border-radius: 8px;
  margin-bottom: 8px;
  border: 1px solid #e0e0e0;
}

.medicine-input {
  flex: 1;
  color: #1a1a1a !important;
  --background: #FFFFFF !important;
}

.save-button {
  --background: #FFFFFF;
  --color: #1e88e5;
  font-weight: 600;
}

.cancel-button {
  --background: #ff4444;
  --color: #FFFFFF;
  font-weight: 600;
}

/* 确保所有Ionic输入组件的样式正确 */
:deep(ion-item) {
  --background: #FFFFFF !important;
}

:deep(ion-input) {
  --background: #FFFFFF !important;
  --color: #1a1a1a !important;
}

:deep(ion-select) {
  --background: #FFFFFF !important;
  --color: #1a1a1a !important;
}

/* 响应式设计 */
@media (max-width: 480px) {
  .container {
    padding: 16px 12px;
  }
  
  .description-title {
    font-size: 20px;
  }
  
  .description-subtitle {
    font-size: 13px;
  }
  
  .stat-number {
    font-size: 20px;
  }
  
  .prescription-item {
    padding: 12px;
  }
  
  .prescription-title {
    font-size: 15px;
  }
  
  .modal-container {
    padding: 16px 12px;
  }
}

/* 动画效果 */
@keyframes fadeInUp {
  from {
    opacity: 0;
    transform: translateY(20px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.page-description,
.stats-card,
.prescription-card,
.action-buttons {
  animation: fadeInUp 0.6s ease-out;
}

.stats-card {
  animation-delay: 0.1s;
}

.prescription-card {
  animation-delay: 0.2s;
}

.action-buttons {
  animation-delay: 0.3s;
}
</style>