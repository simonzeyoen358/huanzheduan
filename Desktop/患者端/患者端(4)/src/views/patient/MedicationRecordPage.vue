<template>
  <ion-page>
    <ion-header class="custom-header">
      <ion-toolbar>
        <ion-buttons slot="start">
          <ion-back-button default-href="/tabs/home"></ion-back-button>
        </ion-buttons>
        <ion-title class="page-title">服药记录</ion-title>
        <ion-buttons slot="end">
          <ion-button @click="showAddModal = true">
            <ion-icon :icon="add" slot="icon-only"></ion-icon>
          </ion-button>
        </ion-buttons>
      </ion-toolbar>
    </ion-header>

    <ion-content class="custom-content">
      <div class="container">
        <!-- 今日服药概览 -->
        <ion-card class="overview-card">
          <ion-card-content>
            <div class="overview-content">
              <div class="overview-item">
                <div class="overview-number">{{ todayRecords.length }}</div>
                <div class="overview-label">今日记录</div>
              </div>
              <div class="overview-item">
                <div class="overview-number">{{ completedToday }}</div>
                <div class="overview-label">已服药</div>
              </div>
              <div class="overview-item">
                <div class="overview-number">{{ adherenceRate }}%</div>
                <div class="overview-label">依从性</div>
              </div>
            </div>
          </ion-card-content>
        </ion-card>

        <!-- 快速记录按钮 -->
        <div class="quick-actions">
          <ion-button expand="block" fill="solid" color="success" @click="quickRecord('taken')" class="quick-button">
            <ion-icon :icon="checkmarkCircle" slot="start"></ion-icon>
            已服药
          </ion-button>
          <ion-button expand="block" fill="outline" color="warning" @click="quickRecord('missed')" class="quick-button">
            <ion-icon :icon="closeCircle" slot="start"></ion-icon>
            漏服
          </ion-button>
        </div>

        <!-- 今日记录 -->
        <div class="section-title">
          <ion-icon :icon="today" class="section-icon"></ion-icon>
          <span>今日记录</span>
        </div>

        <div v-if="todayRecords.length === 0" class="empty-state">
          <img :src="emptyRecordImage" class="empty-icon" alt="暂无记录" />
          <p class="empty-text">今日暂无服药记录</p>
          <ion-button fill="outline" @click="showAddModal = true">
            <ion-icon :icon="add" slot="start"></ion-icon>
            添加记录
          </ion-button>
        </div>

        <ion-card v-for="record in todayRecords" :key="record.id" class="record-card">
          <ion-card-content>
            <div class="record-header">
              <div class="medication-info">
                <h3 class="medication-name">{{ record.medicationName }}</h3>
                <p class="medication-dose">{{ record.dose }}</p>
              </div>
              <div class="record-status" :class="`status-${record.status}`">
                <ion-icon :icon="getStatusIcon(record.status)"></ion-icon>
                <span>{{ getStatusText(record.status) }}</span>
              </div>
            </div>
            
            <div class="record-details">
              <div class="detail-item">
                <ion-icon :icon="time" class="detail-icon"></ion-icon>
                <span>{{ record.time }}</span>
              </div>
            </div>

            <div v-if="record.photos && record.photos.length > 0" class="photo-gallery">
              <div class="photo-item" v-for="(photo, index) in record.photos" :key="index">
                <img :src="photo" alt="服药照片" @click="viewPhoto(photo)" />
              </div>
            </div>
            
            <div class="record-actions">
              <ion-button fill="clear" @click="editRecord(record)" class="edit-button">
                <ion-icon :icon="create" slot="icon-only"></ion-icon>
              </ion-button>
              <ion-button fill="clear" @click="deleteRecord(record.id)" class="delete-button">
                <ion-icon :icon="trash" slot="icon-only"></ion-icon>
              </ion-button>
            </div>
          </ion-card-content>
        </ion-card>

        <!-- 历史记录 -->
        <div class="section-title">
          <ion-icon :icon="calendar" class="section-icon"></ion-icon>
          <span>历史记录</span>
        </div>

        <ion-card v-for="record in historyRecords" :key="record.id" class="record-card">
          <ion-card-content>
            <div class="record-header">
              <div class="medication-info">
                <h3 class="medication-name">{{ record.medicationName }}</h3>
                <p class="medication-dose">{{ record.dose }}</p>
                <p class="record-date">{{ formatDate(record.date) }}</p>
              </div>
              <div class="record-status" :class="`status-${record.status}`">
                <ion-icon :icon="getStatusIcon(record.status)"></ion-icon>
                <span>{{ getStatusText(record.status) }}</span>
              </div>
            </div>
            
            <div class="record-details">
              <div class="detail-item">
                <ion-icon :icon="time" class="detail-icon"></ion-icon>
                <span>{{ record.time }}</span>
              </div>
            </div>

            <div v-if="record.photos && record.photos.length > 0" class="photo-gallery">
              <div class="photo-item" v-for="(photo, index) in record.photos" :key="index">
                <img :src="photo" alt="服药照片" @click="viewPhoto(photo)" />
              </div>
            </div>
          </ion-card-content>
        </ion-card>
      </div>
    </ion-content>

    <!-- 添加/编辑记录模态框 -->
    <ion-modal :is-open="showAddModal" @did-dismiss="closeModal">
      <ion-header>
        <ion-toolbar>
          <ion-title class="modal-title">{{ editingRecord ? '编辑记录' : '添加服药记录' }}</ion-title>
          <ion-buttons slot="end">
            <ion-button @click="closeModal">取消</ion-button>
          </ion-buttons>
        </ion-toolbar>
      </ion-header>
      
      <ion-content class="modal-content">
        <div class="modal-container">
          <!-- 标题区域 -->
          <div class="title-section">
            <h2 class="form-title">{{ editingRecord ? '编辑记录' : '添加服药记录' }}</h2>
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
                  placeholder="请输入药品名称"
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
                  placeholder="如：1片、5ml等"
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

              <ion-item class="form-item">
                <ion-label position="stacked" class="required-label">服药状态 <span class="required-asterisk">*</span></ion-label>
                <ion-select v-model="formData.status" class="custom-select">
                  <ion-select-option value="taken">已服药</ion-select-option>
                  <ion-select-option value="missed">漏服</ion-select-option>
                  <ion-select-option value="partial">部分服用</ion-select-option>
                </ion-select>
              </ion-item>
            </div>
          </div>

          <!-- 服药设置卡片 -->
          <div class="form-card">
            <div class="card-header">
              <ion-icon :icon="time" class="card-icon"></ion-icon>
              <h3 class="card-title">服药设置</h3>
            </div>
            <div class="card-content">
              <ion-item class="form-item">
                <ion-label position="stacked" class="required-label">服药时间 <span class="required-asterisk">*</span></ion-label>
                <ion-datetime v-model="formData.time" presentation="time"></ion-datetime>
              </ion-item>

              <!-- 基于日历的日期选择器 -->
              <ion-item class="form-item">
                <ion-label position="stacked">服药日期</ion-label>
                <div class="calendar-container">
                  <div class="calendar-header">
                    <ion-button size="small" @click="changeMonth(-1)" fill="clear">
                      <ion-icon :icon="chevronBack" slot="icon-only"></ion-icon>
                    </ion-button>
                    <span class="calendar-title">{{ currentYear }}年{{ currentMonth + 1 }}月</span>
                    <ion-button size="small" @click="changeMonth(1)" fill="clear">
                      <ion-icon :icon="chevronForward" slot="icon-only"></ion-icon>
                    </ion-button>
                    <ion-button size="small" @click="goToToday" fill="clear">
                      今天
                    </ion-button>
                  </div>
                  
                  <div class="calendar-weekdays">
                    <div v-for="day in weekDays" :key="day" class="weekday">{{ day }}</div>
                  </div>
                  
                  <div class="calendar-days">
                    <div v-for="(day, index) in calendarDays" :key="index" 
                         class="day"
                         :class="{ 
                           'empty': !day,
                           'current': isCurrentDay(day),
                           'selected': isSelectedDay(day),
                           'has-record': hasRecordOnDay(day)
                         }"
                         @click="selectDate(day)">
                      {{ day ? day : '' }}
                      <div v-if="day && hasRecordOnDay(day)" class="record-dot"></div>
                    </div>
                  </div>
                </div>
              </ion-item>
            </div>
          </div>

          <!-- 附加信息卡片 -->
          <div class="form-card">
            <div class="card-header">
              <ion-icon :icon="documentText" class="card-icon"></ion-icon>
              <h3 class="card-title">附加信息</h3>
            </div>
            <div class="card-content">
              <!-- 拍照功能 -->
              <ion-item class="form-item">
                <ion-label position="stacked" class="photo-label">拍照记录</ion-label>
                <div class="photo-section">
                  <ion-button fill="outline" @click="takePhoto" class="photo-button">
                    <ion-icon :icon="camera" slot="start"></ion-icon>
                    拍照
                  </ion-button>
                  <div v-if="formData.photos && formData.photos.length > 0" class="photo-preview">
                    <div v-for="(photo, index) in formData.photos" :key="index" class="photo-item">
                      <img :src="photo" alt="服药照片" />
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
            <ion-button expand="block" @click="saveRecord" :disabled="!isFormValid">
              {{ editingRecord ? '保存修改' : '添加记录' }}
            </ion-button>
          </div>
        </div>
      </ion-content>
    </ion-modal>

    <!-- 照片查看模态框 -->
    <ion-modal :is-open="showPhotoModal" @did-dismiss="closePhotoModal">
      <ion-header>
        <ion-toolbar>
          <ion-title>服药照片</ion-title>
          <ion-buttons slot="end">
            <ion-button @click="closePhotoModal">关闭</ion-button>
          </ion-buttons>
        </ion-toolbar>
      </ion-header>
      
      <ion-content>
        <div class="photo-viewer">
          <img :src="selectedPhoto" alt="服药照片" class="full-photo" />
        </div>
      </ion-content>
    </ion-modal>
  </ion-page>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue';
import { Camera, CameraResultType, CameraSource } from '@capacitor/camera';
import emptyRecordImage from '@/picture/缺省页_暂无记录.png';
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
  alertController
} from '@ionic/vue';
import { 
  add,
  today,
  calendar,
  checkmarkCircle,
  closeCircle,
  time,
  create,
  trash,
  medical,
  documentText,
  camera,
  close,
  chevronBack,
  chevronForward,
  medkit
} from 'ionicons/icons';

// 服药记录数据类型
interface MedicationRecord {
  id: string;
  medicationName: string;
  dose: string;
  status: 'taken' | 'missed' | 'partial';
  time: string;
  date: string;
  photos?: string[];
  createdAt: string;
}

// 响应式数据
const showAddModal = ref(false);
const showPhotoModal = ref(false);
const editingRecord = ref<MedicationRecord | null>(null);
const selectedPhoto = ref('');
const records = ref<MedicationRecord[]>([]);

// 日历相关数据
const currentDate = ref(new Date());
const currentYear = ref(currentDate.value.getFullYear());
const currentMonth = ref(currentDate.value.getMonth());
const weekDays = ref(['日', '一', '二', '三', '四', '五', '六']);
const calendarDays = ref<(number | null)[]>([]);

// 表单数据
const formData = ref({
  medicationName: '',
  dose: '',
  status: 'taken' as 'taken' | 'missed' | 'partial',
  time: '',
  date: '',
  photos: [] as string[]
});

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

// 监听剂量输入，提供智能提示
const onDoseInput = (event: any) => {
  const value = event.detail?.value || '';
  formData.value.dose = value;
  
  if (value.length > 0) {
    // 检查是否包含数字，如果有则提供单位建议
    if (/\d/.test(value)) {
      filteredDoseUnits.value = doseUnits.value.filter(unit => 
        !value.includes(unit)
      );
      showDoseSuggestions.value = filteredDoseUnits.value.length > 0;
    } else {
      showDoseSuggestions.value = false;
    }
  } else {
    showDoseSuggestions.value = false;
  }
};

// 选择剂量单位
const selectDoseUnit = (unit: string) => {
  formData.value.dose += unit;
  showDoseSuggestions.value = false;
};

// 计算属性
const todayRecords = computed(() => {
  const today = new Date().toDateString();
  return records.value.filter(record => {
    const recordDate = new Date(record.date).toDateString();
    return recordDate === today;
  });
});

const historyRecords = computed(() => {
  const today = new Date().toDateString();
  return records.value.filter(record => {
    const recordDate = new Date(record.date).toDateString();
    return recordDate !== today;
  }).sort((a, b) => new Date(b.date).getTime() - new Date(a.date).getTime());
});

const completedToday = computed(() => {
  return todayRecords.value.filter(record => record.status === 'taken').length;
});

const adherenceRate = computed(() => {
  if (todayRecords.value.length === 0) return 0;
  return Math.round((completedToday.value / todayRecords.value.length) * 100);
});

const isFormValid = computed(() => {
  return formData.value.medicationName.trim() !== '' && 
         formData.value.dose.trim() !== '' && 
         formData.value.time !== '';
});

// 方法
const loadRecords = () => {
  const saved = localStorage.getItem('medicationRecords');
  if (saved) {
    records.value = JSON.parse(saved);
  } else {
    records.value = [
      {
        id: '1',
        medicationName: '阿莫西林',
        dose: '1片',
        status: 'taken',
        time: '08:00',
        date: new Date().toLocaleDateString('zh-CN', { year: 'numeric', month: '2-digit', day: '2-digit' }).replace(/\//g, '-'),
        photos: [],
        createdAt: new Date().toISOString()
      }
    ];
  }
};

const saveRecords = () => {
  localStorage.setItem('medicationRecords', JSON.stringify(records.value));
};

// 准备表单数据的函数
const prepareFormData = (status: 'taken' | 'missed') => {
  // 设置默认时间为当前时间
  const now = new Date();
  const hours = now.getHours().toString().padStart(2, '0');
  const minutes = now.getMinutes().toString().padStart(2, '0');
  
  formData.value = {
    medicationName: '',
    dose: '',
    status: status,
    time: `${hours}:${minutes}`,
    date: now.toLocaleDateString('zh-CN', { year: 'numeric', month: '2-digit', day: '2-digit' }).replace(/\//g, '-'),
    photos: []
  };
  
  editingRecord.value = null;
  showAddModal.value = true;
};

// 保持现有的快速记录功能
const quickRecord = (status: 'taken' | 'missed') => {
  prepareFormData(status);
};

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

const editRecord = (record: MedicationRecord) => {
  editingRecord.value = record;
  formData.value = {
    medicationName: record.medicationName,
    dose: record.dose,
    status: record.status,
    time: record.time,
    date: record.date,
    photos: record.photos || []
  };
  showAddModal.value = true;
};

const deleteRecord = async (id: string) => {
  const alert = await alertController.create({
    header: '确认删除',
    message: '确定要删除这条服药记录吗？',
    buttons: [
      {
        text: '取消',
        role: 'cancel'
      },
      {
        text: '删除',
        role: 'destructive',
        handler: () => {
          records.value = records.value.filter(r => r.id !== id);
          saveRecords();
        }
      }
    ]
  });
  await alert.present();
};

const saveRecord = () => {
  if (!isFormValid.value) return;

  if (editingRecord.value) {
    const index = records.value.findIndex(r => r.id === editingRecord.value!.id);
    if (index !== -1) {
      records.value[index] = {
        ...editingRecord.value,
        ...formData.value
      };
    }
  } else {
    const newRecord: MedicationRecord = {
      id: Date.now().toString(),
      ...formData.value,
      createdAt: new Date().toISOString()
    };
    records.value.push(newRecord);
  }

  saveRecords();
  closeModal();
};

const closeModal = () => {
  showAddModal.value = false;
  editingRecord.value = null;
  formData.value = {
    medicationName: '',
    dose: '',
    status: 'taken',
    time: '',
    date: '',
    photos: []
  };
  
  // 重置智能提示状态
  showMedicationSuggestions.value = false;
  showDoseSuggestions.value = false;
  filteredMedications.value = [];
  filteredDoseUnits.value = [];
};

const getStatusIcon = (status: string) => {
  const iconMap = {
    taken: checkmarkCircle,
    missed: closeCircle,
    partial: time
  };
  return iconMap[status as keyof typeof iconMap] || checkmarkCircle;
};

const getStatusText = (status: string) => {
  const textMap = {
    taken: '已服药',
    missed: '漏服',
    partial: '部分服用'
  };
  return textMap[status as keyof typeof textMap] || '未知';
};

const formatDate = (dateString: string) => {
  const date = new Date(dateString);
  return date.toLocaleDateString('zh-CN', { 
    year: 'numeric', 
    month: '2-digit', 
    day: '2-digit' 
  }).replace(/\//g, '-');
};

// 生成日历数据
const generateCalendarDays = () => {
  const firstDay = new Date(currentYear.value, currentMonth.value, 1);
  const lastDay = new Date(currentYear.value, currentMonth.value + 1, 0);
  const startDay = firstDay.getDay();
  const daysInMonth = lastDay.getDate();
  
  const days: (number | null)[] = [];
  
  // 填充月初空白
  for (let i = 0; i < startDay; i++) {
    days.push(null);
  }
  
  // 填充月中的日期
  for (let i = 1; i <= daysInMonth; i++) {
    days.push(i);
  }
  
  // 填充月末空白使行数完整
  const remainingDays = 42 - days.length; // 6行7列=42个格子
  for (let i = 0; i < remainingDays; i++) {
    days.push(null);
  }
  
  calendarDays.value = days;
};

// 切换月份
const changeMonth = (increment: number) => {
  currentMonth.value += increment;
  
  // 处理年份变更
  if (currentMonth.value > 11) {
    currentMonth.value = 0;
    currentYear.value += 1;
  } else if (currentMonth.value < 0) {
    currentMonth.value = 11;
    currentYear.value -= 1;
  }
  
  generateCalendarDays();
};

// 回到今天
const goToToday = () => {
  const now = new Date();
  currentYear.value = now.getFullYear();
  currentMonth.value = now.getMonth();
  generateCalendarDays();
};

// 选择日期
const selectDate = (day: number | null) => {
  if (!day) return;
  
  const selected = new Date(currentYear.value, currentMonth.value, day);
  // 使用本地时区格式化日期，避免UTC转换导致日期偏移
  const year = selected.getFullYear();
  const month = (selected.getMonth() + 1).toString().padStart(2, '0');
  const date = selected.getDate().toString().padStart(2, '0');
  formData.value.date = `${year}-${month}-${date}`;
  generateCalendarDays(); // 重新生成日历以更新选中状态
};

// 判断是否为当前日期
const isCurrentDay = (day: number | null) => {
  if (!day) return false;
  
  const now = new Date();
  return (
    currentYear.value === now.getFullYear() &&
    currentMonth.value === now.getMonth() &&
    day === now.getDate()
  );
};

// 判断是否为选中的日期
const isSelectedDay = (day: number | null) => {
  if (!day || !formData.value.date) return false;
  
  const selectedDate = new Date(formData.value.date);
  return (
    currentYear.value === selectedDate.getFullYear() &&
    currentMonth.value === selectedDate.getMonth() &&
    day === selectedDate.getDate()
  );
};

// 判断某天是否有服药记录
const hasRecordOnDay = (day: number | null) => {
  if (!day) return false;
  
  const dateToCheck = `${currentYear.value}-${(currentMonth.value + 1).toString().padStart(2, '0')}-${day.toString().padStart(2, '0')}`;
  return records.value.some(record => record.date === dateToCheck);
};

onMounted(() => {
  loadRecords();
  generateCalendarDays();
});
</script>

<style scoped>
ion-page {
  --ion-background-color: #ffffff; 
}

.custom-header {
  --background: transparent;
  backdrop-filter: blur(10px);
}

.page-title {
  font-size: 20px;
  font-weight: 600;
  color: black;
}

.custom-content {
  --background: #ffffff;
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

.quick-actions {
  display: flex;
  gap: 12px;
  margin-bottom: 20px;
}

.quick-button {
  flex: 1;
  height: 48px;
  font-weight: 600;
}

.section-title {
  display: flex;
  align-items: center;
  margin: 20px 0 12px 0;
  font-size: 18px;
  font-weight: 600;
  color: black; /* 白色文字 */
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
  color: black; 
  margin-bottom: 20px;
}

.record-card {
  margin-bottom: 12px;
  border-radius: 12px;
  background-color: #ffffff; /* 白色背景，与浅蓝白色形成对比 */
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1); /* 添加轻微阴影 */
}

.record-header {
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

.record-date {
  font-size: 12px;
  color: var(--ion-color-light);
  margin: 0;
}

.record-status {
  display: flex;
  align-items: center;
  gap: 4px;
  padding: 6px 12px;
  border-radius: 16px;
  font-size: 12px;
  font-weight: 500;
}

.status-taken {
  background: rgba(16, 220, 96, 0.1);
  color: var(--ion-color-success);
}

.status-missed {
  background: rgba(245, 61, 61, 0.1);
  color: var(--ion-color-danger);
}

.status-partial {
  background: rgba(255, 193, 7, 0.1);
  color: var(--ion-color-warning);
}

.record-details {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-bottom: 12px;
}

.detail-item {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  color: var(--ion-color-medium);
}

.detail-icon {
  font-size: 16px;
}

.photo-gallery {
  display: flex;
  gap: 8px;
  margin-bottom: 12px;
  flex-wrap: wrap;
}

.photo-item {
  position: relative;
  width: 60px;
  height: 60px;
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
  top: -8px;
  right: -8px;
  --background: rgba(0, 0, 0, 0.6);
  --color: white;
  --border-radius: 50%;
  width: 20px;
  height: 20px;
  font-size: 12px;
}

.record-actions {
  display: flex;
  align-items: center;
  gap: 8px;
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
  --background: #e6f3ff; /* 浅蓝白色，与页面背景协调 */
}

/* 表单样式 */
.modal-container {
  background-color: #ffffff; /* 白色背景 */
  min-height: 100%;
  padding: 16px;
}

.modal-title {
  font-size: 24px;
  font-weight: 600;
  color: #ffffff;
}

.title-section {
  margin-bottom: 20px;
}

.form-card {
  background-color: #ffffff; /* 白色背景，与浅蓝白色形成对比 */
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

.required-asterisk {
  color: var(--ion-color-danger);
}

.custom-input {
  font-size: 20px;
  --padding-start: 0;
  --padding-end: 0;
  --padding-top: 8px;
  --padding-bottom: 8px;
  margin-top: 4px;
}

.custom-select {
  font-size: 20px;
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

/* 拍照标签样式 */
.photo-label {
  font-size: 20px !important;
  font-weight: 600 !important;
  color: #ffffff !important;
  margin-bottom: 8px !important;
  display: block !important;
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
  background-color: #ffffff; /* 白色背景 */
}

.photo-section {
  width: 100%;
}

.photo-button {
  margin-bottom: 12px;
}

.photo-preview {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.modal-actions {
  margin-top: 24px;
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
  color: #333333; /* 深灰色文字，在浅蓝白色背景上清晰可见 */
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
  color: var(--ion-color-medium);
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
  background-color: #ffffff; /* 白色背景 */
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

.day.has-record {
  font-weight: 500;
}

.record-dot {
  position: absolute;
  bottom: 6px;
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background-color: var(--ion-color-primary);
}

.photo-viewer {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 400px;
  padding: 20px;
}

.full-photo {
  max-width: 100%;
  max-height: 100%;
  border-radius: 8px;
  color: #000000; /* 黑色文字 */
}

@media (max-width: 480px) {
  .container {
    padding: 12px;
  }
  
  .overview-number {
    font-size: 20px;
  }
  
  .medication-name {
    font-size: 16px;
  }
  
  .quick-actions {
    flex-direction: column;
  }
  
  .day {
    min-height: 28px;
    font-size: 13px;
    color: #000000; /* 黑色文字，确保日期数字清晰可见 */
  }
}
</style>





