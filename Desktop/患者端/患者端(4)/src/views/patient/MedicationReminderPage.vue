<template>
  <ion-page>
    <ion-header class="custom-header">
      <ion-toolbar>
        <ion-buttons slot="start">
          <ion-back-button default-href="/tabs/home"></ion-back-button>
        </ion-buttons>
        <ion-title class="page-title">用药提醒</ion-title>
        <ion-buttons slot="end">
          <ion-button @click="showAddModal = true">
            <ion-icon :icon="add" slot="icon-only"></ion-icon>
          </ion-button>
        </ion-buttons>
      </ion-toolbar>
    </ion-header>

    <ion-content class="custom-content">
      <div class="container">
        <!-- 今日提醒概览 -->
        <ion-card class="overview-card">
          <ion-card-content>
            <div class="overview-content">
              <div class="overview-item">
                <div class="overview-number">{{ todayReminders.length }}</div>
                <div class="overview-label">今日提醒</div>
              </div>
              <div class="overview-item">
                <div class="overview-number">{{ completedToday }}</div>
                <div class="overview-label">已完成</div>
              </div>
              <div class="overview-item">
                <div class="overview-number">{{ pendingToday }}</div>
                <div class="overview-label">待完成</div>
              </div>
            </div>
          </ion-card-content>
        </ion-card>

        <!-- 今日提醒列表 -->
        <div class="section-title">
          <ion-icon :icon="today" class="section-icon"></ion-icon>
          <span>今日提醒</span>
        </div>

        <div v-if="todayReminders.length === 0" class="empty-state">
          <ion-icon :icon="checkmarkCircle" class="empty-icon"></ion-icon>
          <p class="empty-text">今日暂无用药提醒</p>
          <ion-button fill="outline" @click="showAddModal = true">
            <ion-icon :icon="add" slot="start"></ion-icon>
            添加提醒
          </ion-button>
        </div>

        <ion-card v-for="reminder in todayReminders" :key="reminder.id" class="reminder-card">
          <ion-card-content>
            <div class="reminder-header">
              <div class="medication-info">
                <h3 class="medication-name">{{ reminder.medicationName }}</h3>
                <p class="medication-dose">{{ reminder.dose }}</p>
              </div>
              <div class="reminder-time">
                <div class="time-display">{{ reminder.time }}</div>
                <div class="time-label">{{ reminder.frequency }}</div>
              </div>
            </div>
            
            <div class="reminder-actions">
              <ion-button 
                :fill="reminder.completed ? 'solid' : 'outline'"
                :color="reminder.completed ? 'success' : 'primary'"
                @click="toggleReminder(reminder.id)"
                class="action-button"
              >
                <ion-icon :icon="reminder.completed ? checkmarkCircle : time" slot="start"></ion-icon>
                {{ reminder.completed ? '已完成' : '标记完成' }}
              </ion-button>
              
              <ion-button fill="clear" @click="editReminder(reminder)" class="edit-button">
                <ion-icon :icon="create" slot="icon-only"></ion-icon>
              </ion-button>
              
              <ion-button fill="clear" @click="deleteReminder(reminder.id)" class="delete-button">
                <ion-icon :icon="trash" slot="icon-only"></ion-icon>
              </ion-button>
            </div>
          </ion-card-content>
        </ion-card>

        <!-- 所有提醒 -->
        <div class="section-title">
          <ion-icon :icon="list" class="section-icon"></ion-icon>
          <span>所有提醒</span>
        </div>

        <ion-card v-for="reminder in allReminders" :key="reminder.id" class="reminder-card">
          <ion-card-content>
            <div class="reminder-header">
              <div class="medication-info">
                <h3 class="medication-name">{{ reminder.medicationName }}</h3>
                <p class="medication-dose">{{ reminder.dose }}</p>
                <p class="medication-period">{{ reminder.startDate }} - {{ reminder.endDate }}</p>
              </div>
              <div class="reminder-time">
                <div class="time-display">{{ reminder.time }}</div>
                <div class="time-label">{{ reminder.frequency }}</div>
              </div>
            </div>
            
            <div class="reminder-actions">
              <ion-button fill="outline" @click="editReminder(reminder)" class="action-button">
                <ion-icon :icon="create" slot="start"></ion-icon>
                编辑
              </ion-button>
              
              <ion-button fill="clear" @click="deleteReminder(reminder.id)" class="delete-button">
                <ion-icon :icon="trash" slot="icon-only"></ion-icon>
              </ion-button>
            </div>
          </ion-card-content>
        </ion-card>
      </div>
    </ion-content>

    <!-- 添加/编辑提醒模态框 -->
    <ion-modal :is-open="showAddModal" @did-dismiss="closeModal">
      <ion-header>
        <ion-toolbar>
          <ion-title class="modal-title">{{ editingReminder ? '编辑提醒' : '添加用药提醒' }}</ion-title>
          <ion-buttons slot="end">
            <ion-button @click="closeModal">取消</ion-button>
          </ion-buttons>
        </ion-toolbar>
      </ion-header>
      
      <ion-content class="modal-content">
        <div class="modal-container">
          <!-- 标题区域 -->
          <div class="title-section">
            <h2 class="form-title">{{ editingReminder ? '编辑提醒' : '添加用药提醒' }}</h2>
          </div>

          <!-- 药品信息卡片 -->
          <div class="form-card">
            <div class="card-header">
              <ion-icon :icon="medkit" class="card-icon"></ion-icon>
              <h3 class="card-title">药品信息</h3>
            </div>
            <div class="card-content">
              <ion-item class="form-item">
                <ion-label position="stacked" class="required-label">药品名称 <span class="required-asterisk">*</span></ion-label>
                <ion-input 
                  v-model="formData.medicationName" 
                  placeholder="请输入药品通用名"
                  :value="formData.medicationName"
                  class="custom-input"
                  @ionInput="onMedicationInput"
                ></ion-input>
                
                <!-- 智能提示列表 -->
                <div v-if="showMedicationSuggestions" class="suggestions-container">
                  <div class="suggestions-list">
                    <div 
                      v-for="medication in filteredMedications" 
                      :key="medication"
                      class="suggestion-item"
                      @click="selectMedication(medication)"
                    >
                      {{ medication }}
                    </div>
                  </div>
                </div>
              </ion-item>

              <ion-item class="form-item">
                <ion-label position="stacked" class="required-label">用药剂量 <span class="required-asterisk">*</span></ion-label>
                <ion-input 
                  v-model="formData.dose" 
                  placeholder="请输入具体剂量"
                  :value="formData.dose"
                  class="custom-input"
                  @ionInput="onDoseInput"
                ></ion-input>
                
                <!-- 剂量单位智能提示 -->
                <div v-if="showDoseSuggestions" class="suggestions-container">
                  <div class="suggestions-list">
                    <div 
                      v-for="unit in filteredDoseUnits" 
                      :key="unit"
                      class="suggestion-item"
                      @click="selectDoseUnit(unit)"
                    >
                      {{ unit }}
                    </div>
                  </div>
                </div>
              </ion-item>
            </div>
          </div>

          <!-- 服用设置卡片 -->
          <div class="form-card">
            <div class="card-header">
              <ion-icon :icon="time" class="card-icon"></ion-icon>
              <h3 class="card-title">服用设置</h3>
            </div>
            <div class="card-content">
              <ion-item class="form-item">
                <ion-label position="stacked" class="required-label">服用时间 <span class="required-asterisk">*</span></ion-label>
                <ion-datetime v-model="formData.time" presentation="time"></ion-datetime>
              </ion-item>

              <ion-item class="form-item">
                <ion-label position="stacked" class="required-label">用药频率 <span class="required-asterisk">*</span></ion-label>
                <div class="frequency-buttons">
                  <ion-button 
                    v-for="freq in frequencyOptions" 
                    :key="freq.value"
                    :fill="formData.frequency === freq.value ? 'solid' : 'outline'"
                    :color="formData.frequency === freq.value ? 'primary' : 'medium'"
                    size="small"
                    @click="formData.frequency = freq.value"
                    class="frequency-btn"
                  >
                    {{ freq.label }}
                  </ion-button>
                </div>
              </ion-item>

              <ion-item class="form-item">
                <ion-label position="stacked" class="required-label">开始日期 <span class="required-asterisk">*</span></ion-label>
                <div class="calendar-container">
                  <div class="calendar-header">
                    <ion-button size="small" @click="changeStartMonth(-1)" fill="clear">
                      <ion-icon :icon="chevronBack" slot="icon-only"></ion-icon>
                    </ion-button>
                    <span class="calendar-title">{{ startYear }}年{{ startMonth + 1 }}月</span>
                    <ion-button size="small" @click="changeStartMonth(1)" fill="clear">
                      <ion-icon :icon="chevronForward" slot="icon-only"></ion-icon>
                    </ion-button>
                    <ion-button size="small" @click="goToStartToday" fill="clear">
                      今天
                    </ion-button>
                  </div>
                  
                  <div class="calendar-weekdays">
                    <div v-for="day in weekDays" :key="day" class="weekday">{{ day }}</div>
                  </div>
                  
                  <div class="calendar-days">
                    <div v-for="(day, index) in startCalendarDays" :key="index" 
                         class="day"
                         :class="{ 
                           'empty': !day,
                           'current': isCurrentStartDay(day),
                           'selected': isSelectedStartDay(day),
                           'disabled': isDisabledStartDay(day)
                         }"
                         @click="selectStartDate(day)">
                      {{ day ? day : '' }}
                    </div>
                  </div>
                </div>
              </ion-item>

              <ion-item class="form-item">
                <ion-label position="stacked" class="required-label">结束日期 <span class="required-asterisk">*</span></ion-label>
                <div class="calendar-container">
                  <div class="calendar-header">
                    <ion-button size="small" @click="changeEndMonth(-1)" fill="clear">
                      <ion-icon :icon="chevronBack" slot="icon-only"></ion-icon>
                    </ion-button>
                    <span class="calendar-title">{{ endYear }}年{{ endMonth + 1 }}月</span>
                    <ion-button size="small" @click="changeEndMonth(1)" fill="clear">
                      <ion-icon :icon="chevronForward" slot="icon-only"></ion-icon>
                    </ion-button>
                    <ion-button size="small" @click="goToEndToday" fill="clear">
                      今天
                    </ion-button>
                  </div>
                  
                  <div class="calendar-weekdays">
                    <div v-for="day in weekDays" :key="day" class="weekday">{{ day }}</div>
                  </div>
                  
                  <div class="calendar-days">
                    <div v-for="(day, index) in endCalendarDays" :key="index" 
                         class="day"
                         :class="{ 
                           'empty': !day,
                           'current': isCurrentEndDay(day),
                           'selected': isSelectedEndDay(day),
                           'disabled': isDisabledEndDay(day)
                         }"
                         @click="selectEndDate(day)">
                      {{ day ? day : '' }}
                    </div>
                  </div>
                </div>
              </ion-item>
            </div>
          </div>

          <!-- 备注卡片 -->
          <div class="form-card">
            <div class="card-header">
              <ion-icon :icon="documentText" class="card-icon"></ion-icon>
              <h3 class="card-title">备注</h3>
            </div>
            <div class="card-content">
              <ion-item class="form-item">
                <ion-label position="stacked" class="notes-label">备注信息</ion-label>
                <ion-textarea 
                  v-model="formData.notes" 
                  placeholder="如：饭前服用、饭后服用等"
                  :value="formData.notes"
                  class="custom-textarea"
                ></ion-textarea>
              </ion-item>
              
              <!-- 备注模板快捷选项 -->
              <div class="note-templates">
                <div class="template-title">常用备注</div>
                <div class="template-buttons">
                  <ion-button 
                    v-for="template in noteTemplates" 
                    :key="template"
                    fill="outline"
                    size="small"
                    color="medium"
                    @click="applyNoteTemplate(template)"
                    class="template-btn"
                  >
                    {{ template }}
                  </ion-button>
                </div>
              </div>
            </div>
          </div>

          <!-- 拍照记录卡片 -->
          <div class="form-card">
            <div class="card-header">
              <ion-icon :icon="camera" class="card-icon"></ion-icon>
              <h3 class="card-title">拍照记录</h3>
            </div>
            <div class="card-content">
              <ion-item class="form-item">
                <ion-label position="stacked" class="photo-label">药品照片</ion-label>
                <div class="photo-section">
                  <ion-button fill="outline" @click="takePhoto" class="photo-button">
                    <ion-icon :icon="camera" slot="start"></ion-icon>
                    拍照
                  </ion-button>
                  <div v-if="formData.photos && formData.photos.length > 0" class="photo-preview">
                    <div v-for="(photo, index) in formData.photos" :key="index" class="photo-item">
                      <img :src="photo" alt="药品照片" @click="viewPhoto(photo)" />
                      <ion-button fill="clear" @click="removePhoto(index)" class="remove-photo">
                        <ion-icon :icon="close" slot="icon-only"></ion-icon>
                      </ion-button>
                    </div>
                  </div>
                </div>
              </ion-item>
            </div>
          </div>

          <div class="modal-actions">
            <ion-button 
              expand="block" 
              @click="saveReminder" 
              :disabled="!isFormValid"
              class="save-button"
            >
              {{ editingReminder ? '保存修改' : '添加提醒' }}
            </ion-button>
          </div>
        </div>
      </ion-content>
    </ion-modal>

    <!-- 照片查看模态框 -->
    <ion-modal :is-open="showPhotoModal" @did-dismiss="closePhotoModal">
      <ion-header>
        <ion-toolbar>
          <ion-title>查看照片</ion-title>
          <ion-buttons slot="end">
            <ion-button @click="closePhotoModal">关闭</ion-button>
          </ion-buttons>
        </ion-toolbar>
      </ion-header>
      <ion-content class="photo-modal-content">
        <div class="photo-container">
          <img :src="selectedPhoto" alt="药品照片" class="full-photo" />
        </div>
      </ion-content>
    </ion-modal>
  </ion-page>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, type Ref } from 'vue';
import { 
  IonPage, 
  IonHeader, 
  IonToolbar, 
  IonTitle, 
  IonContent,
  IonCard,
  IonCardContent,
  IonButton,
  IonIcon,
  IonButtons,
  IonBackButton,
  IonModal,
  IonItem,
  IonLabel,
  IonInput,
  IonDatetime,
  IonSelect,
  IonSelectOption,
  IonTextarea,
  alertController,
  toastController
} from '@ionic/vue';
import { 
  add,
  today,
  list,
  checkmarkCircle,
  time,
  create,
  trash,
  medkit,
  documentText,
  chevronBack,
  chevronForward,
  camera,
  close
} from 'ionicons/icons';

// 提醒数据类型
interface MedicationReminder {
  id: string;
  medicationName: string;
  dose: string;
  time: string;
  frequency: string;
  startDate: string;
  endDate: string;
  notes: string;
  photos?: string[];
  completed: boolean;
  completedAt?: string;
}

// 响应式数据
const showAddModal = ref(false);
const editingReminder = ref<MedicationReminder | null>(null);
const reminders = ref<MedicationReminder[]>([]);

// 日历相关数据
const currentDate = ref(new Date());
const startYear = ref(currentDate.value.getFullYear());
const startMonth = ref(currentDate.value.getMonth());
const endYear = ref(currentDate.value.getFullYear());
const endMonth = ref(currentDate.value.getMonth());
const weekDays = ref(['日', '一', '二', '三', '四', '五', '六']);
const startCalendarDays = ref<(number | null)[]>([]);
const endCalendarDays = ref<(number | null)[]>([]);

// 获取当前日期的本地格式（YYYY-MM-DD）
const getCurrentDate = () => {
  return new Date().toLocaleDateString('zh-CN', { year: 'numeric', month: '2-digit', day: '2-digit' }).replace(/\//g, '-');
};

// 获取一周后日期的本地格式
const getNextWeekDate = () => {
  const nextWeek = new Date();
  nextWeek.setDate(nextWeek.getDate() + 7);
  return nextWeek.toLocaleDateString('zh-CN', { year: 'numeric', month: '2-digit', day: '2-digit' }).replace(/\//g, '-');
};

// 表单数据
const formData = ref({
  medicationName: '',
  dose: '',
  time: '08:00',
  frequency: '每日一次',
  startDate: getCurrentDate(),
  endDate: getNextWeekDate(),
  notes: '',
  photos: [] as string[]
});

// 频率选项
const frequencyOptions = ref([
  { label: '每日一次', value: '每日一次' },
  { label: '每日两次', value: '每日两次' },
  { label: '每日三次', value: '每日三次' },
  { label: '每周一次', value: '每周一次' },
  { label: '每周两次', value: '每周两次' },
  { label: '每周三次', value: '每周三次' },
  { label: '每月一次', value: '每月一次' },
  { label: '需要时服用', value: '需要时服用' }
]);

// 备注模板
const noteTemplates = ref([
  '饭前服用',
  '饭后服用',
  '睡前服用',
  '空腹服用',
  '随餐服用',
  '避免与酒精同服',
  '避免驾驶',
  '可能引起嗜睡'
]);

// 常见药品名称列表（用于智能提示）
const commonMedications = ref([
  '阿莫西林', '头孢克肟', '布洛芬', '对乙酰氨基酚', '阿司匹林',
  '氯雷他定', '西替利嗪', '奥美拉唑', '兰索拉唑', '雷尼替丁',
  '二甲双胍', '格列美脲', '阿卡波糖', '硝苯地平', '氨氯地平',
  '辛伐他汀', '阿托伐他汀', '氯吡格雷', '华法林', '肝素',
  '维生素C', '维生素D', '钙片', '叶酸', '铁剂'
]);

// 常见剂量单位（用于智能提示）
const doseUnits = ref([
  '片', '粒', '胶囊', '支', '毫升', '滴', '毫克', '克', '单位', '贴'
]);

// 显示的智能提示
const showMedicationSuggestions = ref(false);
const showDoseSuggestions = ref(false);
const filteredMedications = ref<string[]>([]);
const filteredDoseUnits = ref<string[]>([]);

// 照片相关
const showPhotoModal = ref(false);
const selectedPhoto = ref('');

// 监听药品名称输入，提供智能提示
const onMedicationInput = (event: any) => {
  const value = event.detail?.value || '';
  formData.value.medicationName = value;
  
  if (value.length > 0) {
    filteredMedications.value = commonMedications.value.filter(med => 
      med.toLowerCase().includes(value.toLowerCase())
    );
    showMedicationSuggestions.value = filteredMedications.value.length > 0;
  } else {
    showMedicationSuggestions.value = false;
  }
};

// 选择药品建议
const selectMedication = (medication: string) => {
  formData.value.medicationName = medication;
  showMedicationSuggestions.value = false;
};

// 监听剂量输入，提供单位智能提示
const onDoseInput = (event: any) => {
  const value = event.detail?.value || '';
  formData.value.dose = value;
  
  // 检查是否输入了数字但没有单位
  const hasNumber = /\d/.test(value);
  const hasUnit = doseUnits.value.some(unit => value.includes(unit));
  
  if (hasNumber && !hasUnit && value.length > 0) {
    filteredDoseUnits.value = doseUnits.value;
    showDoseSuggestions.value = true;
  } else {
    showDoseSuggestions.value = false;
  }
};

// 选择剂量单位
const selectDoseUnit = (unit: string) => {
  // 提取数字部分
  const numberMatch = formData.value.dose.match(/\d+/);
  const number = numberMatch ? numberMatch[0] : '';
  formData.value.dose = `${number}${unit}`;
  showDoseSuggestions.value = false;
};

// 应用备注模板
const applyNoteTemplate = (template: string) => {
  if (formData.value.notes) {
    formData.value.notes += `，${template}`;
  } else {
    formData.value.notes = template;
  }
};

// 计算属性
const todayReminders = computed(() => {
  const today = new Date().toDateString();
  return reminders.value.filter(reminder => {
    const reminderDate = new Date(reminder.startDate).toDateString();
    return reminderDate === today;
  });
});

const allReminders = computed(() => {
  return reminders.value.filter(reminder => {
    const today = new Date().toDateString();
    const reminderDate = new Date(reminder.startDate).toDateString();
    return reminderDate !== today;
  });
});

const completedToday = computed(() => {
  return todayReminders.value.filter(reminder => reminder.completed).length;
});

const pendingToday = computed(() => {
  return todayReminders.value.filter(reminder => !reminder.completed).length;
});

const isFormValid = computed(() => {
  return formData.value.medicationName.trim() !== '' && 
         formData.value.dose.trim() !== '' && 
         formData.value.time !== '' &&
         formData.value.frequency !== '' &&
         formData.value.startDate !== '' &&
         formData.value.endDate !== '';
});

// 方法
const loadReminders = () => {
  // 从localStorage加载数据
  const saved = localStorage.getItem('medicationReminders');
  if (saved) {
    reminders.value = JSON.parse(saved);
  } else {
    // 示例数据
    reminders.value = [
      {
        id: '1',
        medicationName: '阿莫西林',
        dose: '1片',
        time: '08:00',
        frequency: '每日三次',
        startDate: new Date().toLocaleDateString('zh-CN', { year: 'numeric', month: '2-digit', day: '2-digit' }).replace(/\//g, '-'),
        endDate: new Date(Date.now() + 7 * 24 * 60 * 60 * 1000).toLocaleDateString('zh-CN', { year: 'numeric', month: '2-digit', day: '2-digit' }).replace(/\//g, '-'),
        notes: '饭后服用',
        completed: false
      },
      {
        id: '2',
        medicationName: '维生素C',
        dose: '2片',
        time: '20:00',
        frequency: '每日一次',
        startDate: new Date().toLocaleDateString('zh-CN', { year: 'numeric', month: '2-digit', day: '2-digit' }).replace(/\//g, '-'),
        endDate: new Date(Date.now() + 30 * 24 * 60 * 60 * 1000).toLocaleDateString('zh-CN', { year: 'numeric', month: '2-digit', day: '2-digit' }).replace(/\//g, '-'),
        notes: '睡前服用',
        completed: true,
        completedAt: new Date().toISOString()
      }
    ];
  }
};

const saveReminders = () => {
  localStorage.setItem('medicationReminders', JSON.stringify(reminders.value));
};

const toggleReminder = (id: string) => {
  const reminder = reminders.value.find(r => r.id === id);
  if (reminder) {
    reminder.completed = !reminder.completed;
    reminder.completedAt = reminder.completed ? new Date().toISOString() : undefined;
    saveReminders();
  }
};

const editReminder = (reminder: MedicationReminder) => {
  editingReminder.value = reminder;
  formData.value = {
    medicationName: reminder.medicationName,
    dose: reminder.dose,
    time: reminder.time,
    frequency: reminder.frequency,
    startDate: reminder.startDate,
    endDate: reminder.endDate,
    notes: reminder.notes,
    photos: reminder.photos || []
  };
  
  // 设置时间选择器的值
  if (!reminder.time) {
    formData.value.time = '08:00';
  }
  
  showAddModal.value = true;
};

const deleteReminder = async (id: string) => {
  const alert = await alertController.create({
    header: '确认删除',
    message: '确定要删除这个用药提醒吗？',
    buttons: [
      {
        text: '取消',
        role: 'cancel'
      },
      {
        text: '删除',
        role: 'destructive',
        handler: () => {
          reminders.value = reminders.value.filter(r => r.id !== id);
          saveReminders();
        }
      }
    ]
  });
  await alert.present();
};

const saveReminder = async () => {
  // 验证所有必填字段
  if (!formData.value.medicationName.trim()) {
    const toast = await toastController.create({
      message: '请输入药品名称',
      duration: 3000,
      color: 'danger',
      position: 'bottom',
      cssClass: 'error-toast'
    });
    await toast.present();
    return;
  }
  
  if (!formData.value.dose.trim()) {
    const toast = await toastController.create({
      message: '请输入用药剂量',
      duration: 3000,
      color: 'danger',
      position: 'bottom',
      cssClass: 'error-toast'
    });
    await toast.present();
    return;
  }
  
  if (!formData.value.time) {
    const toast = await toastController.create({
      message: '请选择服药时间',
      duration: 3000,
      color: 'danger',
      position: 'bottom',
      cssClass: 'error-toast'
    });
    await toast.present();
    return;
  }
  
  if (!formData.value.frequency) {
    const toast = await toastController.create({
      message: '请选择用药频率',
      duration: 3000,
      color: 'danger',
      position: 'bottom',
      cssClass: 'error-toast'
    });
    await toast.present();
    return;
  }
  
  if (!formData.value.startDate) {
    const toast = await toastController.create({
      message: '请选择开始日期',
      duration: 3000,
      color: 'danger',
      position: 'bottom',
      cssClass: 'error-toast'
    });
    await toast.present();
    return;
  }
  
  if (!formData.value.endDate) {
    const toast = await toastController.create({
      message: '请选择结束日期',
      duration: 3000,
      color: 'danger',
      position: 'bottom',
      cssClass: 'error-toast'
    });
    await toast.present();
    return;
  }
  
  // 验证结束日期不能早于开始日期
  const startDate = new Date(formData.value.startDate);
  const endDate = new Date(formData.value.endDate);
  if (endDate < startDate) {
    const toast = await toastController.create({
      message: '结束日期不能早于开始日期',
      duration: 3000,
      color: 'danger',
      position: 'bottom',
      cssClass: 'error-toast'
    });
    await toast.present();
    return;
  }
  
  if (!isFormValid.value) return;

  if (editingReminder.value) {
    // 编辑现有提醒
    const index = reminders.value.findIndex(r => r.id === editingReminder.value!.id);
    if (index !== -1) {
      reminders.value[index] = {
        ...editingReminder.value,
        ...formData.value
      };
    }
  } else {
    // 添加新提醒
    const newReminder: MedicationReminder = {
      id: Date.now().toString(),
      ...formData.value,
      completed: false
    };
    reminders.value.push(newReminder);
  }

  saveReminders();
  
  // 显示成功提示
  const toast = await toastController.create({
    message: editingReminder.value ? '提醒修改成功' : '提醒添加成功',
    duration: 2000,
    color: 'success',
    position: 'bottom',
    cssClass: 'success-toast'
  });
  await toast.present();
  
  closeModal();
};

const closeModal = () => {
  showAddModal.value = false;
  editingReminder.value = null;
  formData.value = {
    medicationName: '',
    dose: '',
    time: '',
    frequency: '每日一次',
    startDate: getCurrentDate(),
    endDate: getNextWeekDate(),
    notes: '',
    photos: [] as string[]
  };
  
  // 重置时间选择器
  formData.value.time = '08:00';
};

// 拍照功能
const takePhoto = async () => {
  try {
    // 模拟拍照功能
    const mockPhoto = 'data:image/jpeg;base64,/9j/4AAQSkZJRgABAQEAYABgAAD/2wBDAAYEBQYFBAYGBQYHBwYIChAKCgkJChQODwwQFxQYGBcUFhYaHSUfGhsjHBYWICwgIyYnKSopGR8tMC0oMCUoKSj/2wBDAQcHBwoIChMKChMoGhYaKCgoKCgoKCgoKCgoKCgoKCgoKCgoKCgoKCgoKCgoKCgoKCgoKCgoKCgoKCgoKCgoKCj/wAARCAABAAEDASIAAhEBAxEB/8QAFQABAQAAAAAAAAAAAAAAAAAAAAv/xAAUEAEAAAAAAAAAAAAAAAAAAAAA/8QAFQEBAQAAAAAAAAAAAAAAAAAAAAX/xAAUEQEAAAAAAAAAAAAAAAAAAAAA/9oADAMBAAIRAxEAPwCdABmX/9k=';
    formData.value.photos.push(mockPhoto);
  } catch (error) {
    console.error('拍照失败:', error);
    const alert = await alertController.create({
      header: '拍照失败',
      message: '无法访问相机，请检查权限设置',
      buttons: ['确定']
    });
    await alert.present();
  }
};

const removePhoto = (index: number) => {
  formData.value.photos.splice(index, 1);
};

const viewPhoto = (photo: string) => {
  selectedPhoto.value = photo;
  showPhotoModal.value = true;
};

const closePhotoModal = () => {
  showPhotoModal.value = false;
  selectedPhoto.value = '';
};

// 重置智能提示状态
const resetSuggestions = () => {
  showMedicationSuggestions.value = false;
  showDoseSuggestions.value = false;
};

// 日期验证函数
const validateDates = async () => {
    if (!formData.value.startDate || !formData.value.endDate) {
      return;
    }
    
    // 将日期字符串转换为Date对象进行比较
    const startDate = new Date(formData.value.startDate);
    const endDate = new Date(formData.value.endDate);
    
    // 验证结束日期是否早于开始日期
    if (endDate < startDate) {
      // 显示中文错误提示
      const toast = await toastController.create({
        message: '结束日期不能早于开始日期，请重新选择',
        duration: 3000,
        color: 'danger',
        position: 'bottom',
        cssClass: 'error-toast'
      });
      await toast.present();
      
      // 重置结束日期为开始日期
      formData.value.endDate = formData.value.startDate;
    }
  };

// 生成日历数据
const generateCalendarDays = (year: number, month: number, targetArray: Ref<(number | null)[]>) => {
    try {
      // 参数验证
      if (!targetArray || !targetArray.value) {
        console.error('generateCalendarDays: targetArray is not a valid ref');
        return;
      }
      
      if (typeof year !== 'number' || typeof month !== 'number') {
        console.error('generateCalendarDays: year and month must be numbers');
        return;
      }
      
      if (month < 0 || month > 11) {
        console.error('generateCalendarDays: month must be between 0 and 11');
        return;
      }
      
      const firstDay = new Date(year, month, 1);
      const lastDay = new Date(year, month + 1, 0);
      const startDay = firstDay.getDay();
      const daysInMonth = lastDay.getDate();
      
      // 创建新数组而不是修改原数组，确保响应式更新
      const newCalendarDays: (number | null)[] = [];
      
      // 填充月初空白
      for (let i = 0; i < startDay; i++) {
        newCalendarDays.push(null);
      }
      
      // 填充月中的日期
      for (let i = 1; i <= daysInMonth; i++) {
        newCalendarDays.push(i);
      }
      
      // 填充月末空白使行数完整
      const remainingDays = 42 - newCalendarDays.length; // 6行7列=42个格子
      for (let i = 0; i < remainingDays; i++) {
        newCalendarDays.push(null);
      }
      
      // 一次性替换整个数组，确保Vue能正确追踪变化
      targetArray.value = newCalendarDays;
    } catch (error) {
      console.error('Error in generateCalendarDays:', error);
      // 出错时提供默认值
      targetArray.value = Array(42).fill(null);
    }
  };

// 开始日期日历相关函数
const changeStartMonth = (increment: number) => {
    try {
      startMonth.value += increment;
      
      // 处理年份变更
      if (startMonth.value > 11) {
        startMonth.value = 0;
        startYear.value += 1;
      } else if (startMonth.value < 0) {
        startMonth.value = 11;
        startYear.value -= 1;
      }
      
      generateCalendarDays(startYear.value, startMonth.value, startCalendarDays);
    } catch (error) {
      console.error('Error in changeStartMonth:', error);
      // 重置为当前日期
      goToStartToday();
    }
  };

const goToStartToday = () => {
    try {
      const now = new Date();
      startYear.value = now.getFullYear();
      startMonth.value = now.getMonth();
      generateCalendarDays(startYear.value, startMonth.value, startCalendarDays);
    } catch (error) {
      console.error('Error in goToStartToday:', error);
      // 提供默认值
      startYear.value = new Date().getFullYear();
      startMonth.value = new Date().getMonth();
      startCalendarDays.value = Array(42).fill(null);
    }
  };

const selectStartDate = (day: number | null) => {
    if (!day) return;
    
    const selected = new Date(startYear.value, startMonth.value, day);
    // 使用本地时区格式化日期，避免UTC转换导致日期偏移
    const year = selected.getFullYear();
    const month = (selected.getMonth() + 1).toString().padStart(2, '0');
    const date = selected.getDate().toString().padStart(2, '0');
    formData.value.startDate = `${year}-${month}-${date}`;
    
    // 如果结束日期早于新选择的开始日期，则重置结束日期
    if (formData.value.endDate) {
      const endDate = new Date(formData.value.endDate);
      // 只比较日期部分，忽略时间部分
      const selectedDateOnly = new Date(selected.getFullYear(), selected.getMonth(), selected.getDate());
      const endDateOnly = new Date(endDate.getFullYear(), endDate.getMonth(), endDate.getDate());
      
      if (endDateOnly < selectedDateOnly) {
        // 将结束日期设置为开始日期
        formData.value.endDate = formData.value.startDate;
        // 更新结束日期日历的年月为开始日期的年月
        endYear.value = startYear.value;
        endMonth.value = startMonth.value;
      }
    }
    
    generateCalendarDays(startYear.value, startMonth.value, startCalendarDays);
    generateCalendarDays(endYear.value, endMonth.value, endCalendarDays);
  };

  const isCurrentStartDay = (day: number | null) => {
    if (!day) return false;
    
    const now = new Date();
    return (
      startYear.value === now.getFullYear() &&
      startMonth.value === now.getMonth() &&
      day === now.getDate()
    );
  };

  const isSelectedStartDay = (day: number | null) => {
    if (!day || !formData.value.startDate) return false;
    
    const selectedDate = new Date(formData.value.startDate);
    return (
      startYear.value === selectedDate.getFullYear() &&
      startMonth.value === selectedDate.getMonth() &&
      day === selectedDate.getDate()
    );
  };

  const isDisabledStartDay = (day: number | null) => {
    // 开始日期不能禁用任何日期
    return false;
  };

// 结束日期日历相关函数
const changeEndMonth = (increment: number) => {
    try {
      endMonth.value += increment;
      
      // 处理年份变更
      if (endMonth.value > 11) {
        endMonth.value = 0;
        endYear.value += 1;
      } else if (endMonth.value < 0) {
        endMonth.value = 11;
        endYear.value -= 1;
      }
      
      generateCalendarDays(endYear.value, endMonth.value, endCalendarDays);
    } catch (error) {
      console.error('Error in changeEndMonth:', error);
      // 重置为当前日期
      goToEndToday();
    }
  };

const goToEndToday = () => {
    try {
      const now = new Date();
      endYear.value = now.getFullYear();
      endMonth.value = now.getMonth();
      generateCalendarDays(endYear.value, endMonth.value, endCalendarDays);
    } catch (error) {
      console.error('Error in goToEndToday:', error);
      // 提供默认值
      endYear.value = new Date().getFullYear();
      endMonth.value = new Date().getMonth();
      endCalendarDays.value = Array(42).fill(null);
    }
  };

const selectEndDate = (day: number | null) => {
    if (!day) return;
    
    const selected = new Date(endYear.value, endMonth.value, day);
    const startDate = new Date(formData.value.startDate);
    
    // 只比较日期部分，忽略时间部分
    const selectedDateOnly = new Date(selected.getFullYear(), selected.getMonth(), selected.getDate());
    const startDateOnly = new Date(startDate.getFullYear(), startDate.getMonth(), startDate.getDate());
    
    // 检查选择的结束日期是否早于开始日期
    if (selectedDateOnly < startDateOnly) {
      // 显示错误提示
      toastController.create({
        message: '结束日期不能早于开始日期，请重新选择',
        duration: 3000,
        color: 'danger',
        position: 'bottom',
        cssClass: 'error-toast'
      }).then(toast => toast.present());
      return;
    }
    
    // 使用本地时区格式化日期，避免UTC转换导致日期偏移
    const year = selected.getFullYear();
    const month = (selected.getMonth() + 1).toString().padStart(2, '0');
    const date = selected.getDate().toString().padStart(2, '0');
    formData.value.endDate = `${year}-${month}-${date}`;
    generateCalendarDays(endYear.value, endMonth.value, endCalendarDays);
  };

const isCurrentEndDay = (day: number | null) => {
    if (!day) return false;
    
    const now = new Date();
    return (
      endYear.value === now.getFullYear() &&
      endMonth.value === now.getMonth() &&
      day === now.getDate()
    );
  };

const isSelectedEndDay = (day: number | null) => {
    if (!day || !formData.value.endDate) return false;
    
    const selectedDate = new Date(formData.value.endDate);
    return (
      endYear.value === selectedDate.getFullYear() &&
      endMonth.value === selectedDate.getMonth() &&
      day === selectedDate.getDate()
    );
  };

const isDisabledEndDay = (day: number | null) => {
    if (!day || !formData.value.startDate) return false;
    
    const selectedDate = new Date(endYear.value, endMonth.value, day);
    const startDate = new Date(formData.value.startDate);
    
    // 只禁用严格早于开始日期的日期，允许选择开始日期当天及之后的日期
    // 注意：这里需要比较日期部分，忽略时间部分
    const selectedDateOnly = new Date(selectedDate.getFullYear(), selectedDate.getMonth(), selectedDate.getDate());
    const startDateOnly = new Date(startDate.getFullYear(), startDate.getMonth(), startDate.getDate());
    
    return selectedDateOnly < startDateOnly;
  };

// 生命周期
onMounted(() => {
     try {
       loadReminders();
       // 初始化日历数据
       generateCalendarDays(startYear.value, startMonth.value, startCalendarDays);
       generateCalendarDays(endYear.value, endMonth.value, endCalendarDays);
     } catch (error) {
       console.error('Error in onMounted:', error);
       // 提供默认值
       startYear.value = new Date().getFullYear();
       startMonth.value = new Date().getMonth();
       endYear.value = new Date().getFullYear();
       endMonth.value = new Date().getMonth();
       startCalendarDays.value = Array(42).fill(null);
       endCalendarDays.value = Array(42).fill(null);
     }
   });
</script>

<style scoped>
ion-page {
  --ion-background-color: #e6f3ff; 
}

.custom-header {
  --background: transparent;
  backdrop-filter: blur(10px);
}

.page-title {
  font-size: 20px;
  font-weight: 600;
  color: #333333;
}

.custom-content {
  --background: #e6f3ff;
}

.container {
  padding: 16px;
}

.overview-card {
  margin-bottom: 20px;
  border-radius: 12px;
  background-color: #ffffff; /* 白色背景，与浅蓝白色形成对比 */
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1); /* 添加轻微阴影 */
}

.overview-content {
  display: flex;
  justify-content: space-around;
  text-align: center;
}

.overview-item {
  flex: 1;
}

.overview-number {
  font-size: 24px;
  font-weight: 700;
  color: var(--ion-color-primary);
  margin-bottom: 4px;
}

.overview-label {
  font-size: 14px;
  color: var(--ion-color-medium);
}

.section-title {
  display: flex;
  align-items: center;
  margin: 20px 0 12px 0;
  font-size: 18px;
  font-weight: 600;
  color: #333333;
}

.section-icon {
  margin-right: 8px;
  color: #007AFF; /* 白色图标，在浅蓝白色背景上可见 */
}

.empty-state {
  text-align: center;
  padding: 40px 20px;
}

.empty-icon {
  font-size: 48px;
  color: #007AFF; 
  margin-bottom: 16px;
}

.empty-text {
  font-size: 16px;
  color: #333333;
  margin-bottom: 20px;
}

.reminder-card {
  margin-bottom: 12px;
  border-radius: 12px;
  background-color: #ffffff; /* 白色背景，与浅蓝白色形成对比 */
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1); 
}

.reminder-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 16px;
}

.medication-info {
  flex: 1;
}

.medication-name {
  font-size: 18px;
  font-weight: 600;
  color: #333333; /* 深灰色文字，在白色背景上清晰可见 */
  margin: 0 0 4px 0;
}

.medication-dose {
  font-size: 14px;
  color: var(--ion-color-medium);
  margin: 0 0 4px 0;
}

.medication-period {
  font-size: 12px;
  color: var(--ion-color-light);
  margin: 0;
}

.reminder-time {
  text-align: right;
}

.time-display {
  font-size: 20px;
  font-weight: 700;
  color: var(--ion-color-primary);
}

.time-label {
  font-size: 12px;
  color: var(--ion-color-medium);
}

.reminder-actions {
  display: flex;
  align-items: center;
  gap: 8px;
}

.action-button {
  flex: 1;
}

.edit-button,
.delete-button {
  --color: var(--ion-color-medium);
}

.delete-button {
  --color: var(--ion-color-danger);
}

.modal-content {
  padding: 16px;
  --background: black; /* 浅蓝白色，与页面背景协调 */
}

.modal-actions {
  margin-top: 24px;
}

.modal-container {
  background-color: #e6f3ff; /* 浅蓝白色，与页面背景协调 */
  min-height: 100%;
  padding: 16px;
}

.save-button {
  --background: var(--ion-color-primary);
  --color: white;
  margin-top: 16px;
}

/* 按钮组样式 */
.frequency-buttons {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 8px;
}

.frequency-btn {
  flex: 1 0 calc(25% - 8px);
  min-width: 100px;
}

.template-buttons {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 8px;
}

.template-btn {
  flex: 1 0 calc(20% - 8px);
  min-width: 100px;
}

/* 表单样式 */
.modal-title {
  font-size: 24px;
  font-weight: 600;
  color: #ffffff;
}

.form-card {
  background-color: #333333; /* 白色背景，与浅蓝白色形成对比 */
  border-radius: 12px;
  margin-bottom: 20px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1); /* 添加轻微阴影 */
  overflow: hidden;
}

.card-header {
  display: flex;
  align-items: center;
  padding: 16px;
  background-color: #f8f9fa;
  border-bottom: 1px solid #e9ecef;
}

.card-icon {
  margin-right: 8px;
  color: var(--ion-color-primary);
}

.card-content {
  padding: 16px;
}

.form-title {
  font-size: 25px;
  font-weight: 600;
  color: #333333; /* 深灰色文字，在浅蓝白色背景上清晰可见 */
  margin-bottom: 16px;
}

.card-title {
  font-size: 18px;
  font-weight: 600;
  color: #333333; /* 深灰色文字，在浅蓝白色背景上清晰可见 */
}

.form-item {
  margin-bottom: 24px;
  position: relative;
}

.required-label {
  font-size: 20px !important;
  font-weight: 600 !important;
  color: #ffffff !important;
  margin-bottom: 8px !important;
  display: block !important;
}

.custom-input {
  font-size: 20px;
  color: #333333;
  --padding-start: 0;
  --padding-end: 0;
  --padding-top: 8px;
  --padding-bottom: 8px;
  margin-top: 4px;
}

.custom-textarea {
  font-size: 16px;
  --padding-start: 0;
  --padding-end: 0;
  --padding-top: 8px;
  --padding-bottom: 8px;
  margin-top: 4px;
}

/* 备注模板样式 */
.note-templates {
  margin-top: 16px;
}

.template-title {
  font-size: 20px;
  color: var(--ion-color-medium);
  margin-bottom: 8px;
}

/* 备注标签样式 */
.notes-label {
  font-size: 20px !important;
  font-weight: 600 !important;
  color: #ffffff !important;
  margin-bottom: 8px !important;
  display: block !important;
}

/* 药品照片标签样式 */
.photo-label {
  font-size: 20px !important;
  font-weight: 600 !important;
  color: #ffffff !important;
  margin-bottom: 16px !important;
  display: block !important;
}

/* 日历样式 */
.calendar-container {
  width: 100%;
  border: 1px solid #e9ecef;
  border-radius: 8px;
  overflow: hidden;
  background-color: #ffffff; /* 白色背景 */
  margin-top: 8px;
  margin-bottom: 16px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

.calendar-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px;
  background-color: #f8f9fa; /* 浅灰色背景 */
  border-bottom: 1px solid #e9ecef;
}

.calendar-title {
  font-size: 16px;
  font-weight: 600;
  color: #000000; /* 黑色文字，在浅蓝白色背景上清晰可见 */
}

.calendar-weekdays {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  text-align: center;
  padding: 8px 0;
  background-color: #f8f9fa; /* 浅灰色背景 */
  border-bottom: 1px solid #e9ecef;
}

.weekday {
  font-size: 14px;
  font-weight: 500;
  color: #000000; /* 黑色文字 */
  padding: 8px 0;
}

.calendar-days {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  gap: 2px;
  padding: 8px;
}

.day {
  aspect-ratio: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  position: relative;
  cursor: pointer;
  font-size: 14px;
  color: #000000; /* 黑色文字，确保日期数字清晰可见 */
  border-radius: 50%;
  transition: all 0.3s ease;
  transform: scale(1);
  min-height: 32px;
}

.day:not(.empty):hover {
  background-color: #e6f3ff; /* 浅蓝白色，与页面背景协调 */
  transform: scale(1.1);
}

.day.empty {
  cursor: default;
}

.day.current {
  font-weight: 700;
  color: #000000; /* 黑色文字，确保当前日期清晰可见 */
  position: relative;
}

.day.current::after {
  content: '';
  position: absolute;
  bottom: 2px;
  left: 50%;
  transform: translateX(-50%);
  width: 4px;
  height: 4px;
  background-color: var(--ion-color-primary);
  border-radius: 50%;
}

.day.selected {
  background-color: var(--ion-color-primary);
  color: #000000; /* 黑色文字，确保选中日期清晰可见 */
}

.day.disabled {
  color: var(--ion-color-medium);
  cursor: not-allowed;
  opacity: 0.5;
}

.day.disabled:hover {
  background-color: transparent;
  transform: scale(1);
}

/* 成功提示样式 */
.success-toast {
  --background: var(--ion-color-success);
  --color: var(--ion-color-success-contrast);
  font-weight: 600;
}

/* 错误提示样式 */
.error-toast {
  --background: var(--ion-color-danger);
  --color: var(--ion-color-danger-contrast);
  font-weight: 600;
}

/* 自定义日历样式 */
.custom-datetime {
  --background: transparent;
  --padding-start: 0;
  --padding-end: 0;
}

/* 拍照功能样式 */
.photo-section {
  width: 100%;
  margin-top: 8px;
}

.photo-button {
  margin-bottom: 12px;
}

.photo-preview {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 8px;
}

.photo-item {
  position: relative;
  width: 80px;
  height: 80px;
  border-radius: 8px;
  overflow: hidden;
}

.photo-item img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  cursor: pointer;
  color: #000000; /* 黑色文字 */
}

.remove-photo {
  position: absolute;
  top: 4px;
  right: 4px;
  --background: rgba(0, 0, 0, 0.6);
  --color: white;
  --border-radius: 50%;
  width: 24px;
  height: 24px;
  --padding-start: 0;
  --padding-end: 0;
  --padding-top: 0;
  --padding-bottom: 0;
}

.photo-modal-content {
  display: flex;
  justify-content: center;
  align-items: center;
  padding: 16px;
}

.photo-container {
  width: 100%;
  max-width: 500px;
}

.full-photo {
  width: 100%;
  height: auto;
  border-radius: 8px;
  color: #000000; /* 黑色文字 */
}

/* 智能提示样式 */
.suggestions-container {
  position: relative;
  z-index: 9999;
  margin-top: 4px;
}

.suggestions-list {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  background-color: #ffffff;
  border: 1px solid #e9ecef;
  border-radius: 8px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
  max-height: 200px;
  overflow-y: auto;
  z-index: 9999;
  margin-top: 8px;
}

.suggestion-item {
  padding: 12px 16px;
  cursor: pointer;
  border-bottom: 1px solid #f8f9fa;
  transition: background-color 0.2s;
  color: #333333; /* 深灰色文字，在白色背景上清晰可见 */
  line-height: 1.4;
}

.suggestion-item:last-child {
  border-bottom: none;
}

.suggestion-item:hover {
  background-color: #e6f3ff; /* 浅蓝白色，与页面背景协调 */
}

/* 必填项星号样式 */
.required-asterisk {
  color: #ff0000; /* 红色星号 */
}

/* 响应式样式 */
@media (max-width: 768px) {
  .container {
    padding: 12px;
  }
  
  .modal-title {
    font-size: 20px;
  }
  
  .form-title {
    font-size: 18px;
    margin-bottom: 12px;
  }
  
  .card-title {
    font-size: 16px;
  }
  
  .required-label {
    font-size: 15px !important;
  }
  
  .photo-label {
    font-size: 15px !important;
  }
  
  .custom-input,
  .custom-textarea {
    font-size: 15px;
  }
  
  .form-item {
    margin-bottom: 20px;
  }
  
  .overview-card {
    margin-bottom: 16px;
  }
  
  .reminder-card {
    margin-bottom: 10px;
  }
  
  .form-card {
    margin-bottom: 14px;
  }
  
  .calendar-container {
    margin-bottom: 14px;
  }
  
  .photo-section {
    margin-bottom: 14px;
  }
  
  .day {
    min-height: 28px;
    font-size: 13px;
    color: #000000; /* 黑色文字，确保日期数字清晰可见 */
  }
}

@media (max-width: 480px) {
  .container {
    padding: 10px;
  }
  
  .modal-title {
    font-size: 18px;
  }
  
  .form-title {
    font-size: 16px;
    margin-bottom: 10px;
  }
  
  .card-title {
    font-size: 15px;
  }
  
  .required-label {
    font-size: 14px !important;
  }
  
  .photo-label {
    font-size: 14px !important;
  }
  
  .custom-input,
  .custom-textarea {
    font-size: 14px;
  }
  
  .form-item {
    margin-bottom: 18px;
  }
  
  .overview-card {
    margin-bottom: 12px;
  }
  
  .reminder-card {
    margin-bottom: 8px;
  }
  
  .form-card {
    margin-bottom: 12px;
  }
  
  .modal-container {
    padding: 12px;
  }
  
  .calendar-container {
    margin-bottom: 12px;
  }
  
  .photo-section {
    margin-bottom: 12px;
  }
  
  .frequency-buttons {
    display: flex;
    flex-wrap: wrap;
    gap: 6px;
  }
  
  .frequency-btn {
    flex: 1 0 calc(50% - 6px);
    margin: 0;
    font-size: 13px;
  }
  
  .template-buttons {
    display: flex;
    flex-wrap: wrap;
    gap: 6px;
  }
  
  .template-btn {
    flex: 1 0 calc(33.333% - 6px);
    margin: 0;
    font-size: 13px;
  }
  
  .day {
    min-height: 26px;
    font-size: 12px;
    color: #000000; /* 黑色文字，确保日期数字清晰可见 */
  }
  
  .calendar-header {
    padding: 8px;
  }
  
  .calendar-title {
    font-size: 14px;
  }
  
  .weekday {
    font-size: 12px;
    padding: 6px 0;
    color: #000000; /* 黑色文字 */
  }
  
  .calendar-days {
    padding: 6px;
    gap: 1px;
  }
}

@media (max-width: 360px) {
  .container {
    padding: 8px;
  }
  
  .modal-title {
    font-size: 16px;
  }
  
  .form-title {
    font-size: 15px;
    margin-bottom: 8px;
  }
  
  .card-title {
    font-size: 14px;
  }
  
  .required-label {
    font-size: 13px !important;
  }
  
  .photo-label {
    font-size: 13px !important;
  }
  
  .custom-input,
  .custom-textarea {
    font-size: 13px;
  }
  
  .form-item {
    margin-bottom: 16px;
  }
  
  .overview-card {
    margin-bottom: 10px;
  }
  
  .reminder-card {
    margin-bottom: 6px;
  }
  
  .form-card {
    margin-bottom: 10px;
  }
  
  .modal-container {
    padding: 10px;
  }
  
  .calendar-container {
    margin-bottom: 10px;
  }
  
  .photo-section {
    margin-bottom: 10px;
  }
  
  .frequency-buttons {
    display: flex;
    flex-wrap: wrap;
    gap: 4px;
  }
  
  .frequency-btn {
    flex: 1 0 calc(50% - 4px);
    margin: 0;
    font-size: 12px;
  }
  
  .template-buttons {
    display: flex;
    flex-wrap: wrap;
    gap: 4px;
  }
  
  .template-btn {
    flex: 1 0 calc(33.333% - 4px);
    margin: 0;
    font-size: 12px;
  }
  
  .day {
    min-height: 24px;
    font-size: 11px;
    color: #000000; /* 黑色文字，确保日期数字清晰可见 */
  }
  
  .calendar-header {
    padding: 6px;
  }
  
  .calendar-title {
    font-size: 13px;
  }
  
  .weekday {
    font-size: 11px;
    padding: 4px 0;
    color: #000000; /* 黑色文字 */
  }
  
  .calendar-days {
    padding: 4px;
    gap: 1px;
  }
}
</style>









