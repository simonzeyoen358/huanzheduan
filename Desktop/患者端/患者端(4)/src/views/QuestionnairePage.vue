<template>
  <ion-page>
    <ion-header class="custom-header">
      <ion-toolbar>
        <ion-button fill="clear" class="back-btn" @click="goBack">
          <img src="@/picture/returnjiantou.png" alt="返回" class="back-icon" />
        </ion-button>
        <ion-title class="page-title">患者健康管理信息表</ion-title>
      </ion-toolbar>
    </ion-header>
    
    <ion-content class="questionnaire-content">
      <div class="questionnaire-container">
        <div class="progress-section">
          <div class="progress-bar">
            <div class="progress-fill" :style="{ width: progressPercentage + '%' }"></div>
          </div>
          <div class="progress-text">{{ currentStep }} / {{ totalSteps }}</div>
        </div>

        <div class="form-container">
          <div v-if="currentStep === 1" class="form-layer layer-red">
            <div class="layer-header">
              <h2 class="layer-title">第一层 - 核心必填信息</h2>
              <p class="layer-description">首次注册强制填写</p>
            </div>
            <div class="form-fields">
              <div class="form-item">
                <label class="form-label required">过敏史</label>
                <div class="allergy-container">
                  <!-- 食物过敏 -->
                  <div class="allergy-category" :class="{ expanded: expandedCategories['food'] }">
                    <div class="category-header" @click="toggleCategory('food')">
                      <h3 class="category-title">食物过敏</h3>
                      <span class="expand-icon">{{ expandedCategories['food'] ? '▼' : '▶' }}</span>
                    </div>
                    <div class="category-content" v-show="expandedCategories['food']">
                      <div class="allergen-group">
                        <p class="group-title">八大常见致敏食物</p>
                        <div class="checkbox-grid">
                          <div class="checkbox-item" v-for="item in allergenOptions.food.main" :key="item.value">
                            <input type="checkbox" :id="`food-main-${item.value}`" :value="item.value" v-model="selectedAllergens.food.main" />
                            <label :for="`food-main-${item.value}`">{{ item.label }}</label>
                          </div>
                        </div>
                      </div>
                      <div class="allergen-group">
                        <p class="group-title">其他常见食物</p>
                        <div class="checkbox-grid">
                          <div class="checkbox-item" v-for="item in allergenOptions.food.other" :key="item.value">
                            <input type="checkbox" :id="`food-other-${item.value}`" :value="item.value" v-model="selectedAllergens.food.other" />
                            <label :for="`food-other-${item.value}`">{{ item.label }}</label>
                          </div>
                        </div>
                      </div>
                      <div class="symptom-input">
                        <textarea v-model="allergySymptoms.food" placeholder="请输入您的食物过敏症状" class="form-textarea" :rows="2"></textarea>
                      </div>
                    </div>
                  </div>

                  <!-- 药物过敏（重点突出） -->
                  <div class="allergy-category medication-allergy" :class="{ expanded: expandedCategories['medication'] }">
                    <div class="category-header" @click="toggleCategory('medication')">
                      <h3 class="category-title">药物过敏 <span class="warning-tag">重要</span></h3>
                      <span class="expand-icon">{{ expandedCategories['medication'] ? '▼' : '▶' }}</span>
                    </div>
                    <div class="category-content" v-show="expandedCategories['medication']">
                      <div class="warning-message">药物过敏信息对医疗安全至关重要，请务必如实填写</div>
                      <div class="allergen-group" v-for="(group, groupKey) in allergenOptions.medication" :key="groupKey">
                        <p class="group-title">{{ group.title }}</p>
                        <div class="checkbox-grid">
                          <div class="checkbox-item" v-for="(item, idx) in group.items" :key="idx">
                            <input type="checkbox" :id="`medication-${groupKey}-${idx}`" :value="item.value" v-model="(selectedAllergens.medication as any)[groupKey]" />
                            <label :for="`medication-${groupKey}-${idx}`">{{ item.label }}</label>
                          </div>
                        </div>
                      </div>
                      <div class="symptom-input">
                        <textarea v-model="allergySymptoms.medication" placeholder="请详细描述您的药物过敏症状，包括严重程度和反应时间" class="form-textarea" :rows="3"></textarea>
                      </div>
                    </div>
                  </div>

                  <!-- 环境过敏 -->
                  <div class="allergy-category" :class="{ expanded: expandedCategories['environmental'] }">
                    <div class="category-header" @click="toggleCategory('environmental')">
                      <h3 class="category-title">环境过敏</h3>
                      <span class="expand-icon">{{ expandedCategories['environmental'] ? '▼' : '▶' }}</span>
                    </div>
                    <div class="category-content" v-show="expandedCategories['environmental']">
                      <div class="checkbox-grid">
                        <div class="checkbox-item" v-for="item in allergenOptions.environmental" :key="item.value">
                          <input type="checkbox" :id="`env-${item.value}`" :value="item.value" v-model="selectedAllergens.environmental" />
                          <label :for="`env-${item.value}`">{{ item.label }}</label>
                        </div>
                      </div>
                      <div class="symptom-input">
                        <textarea v-model="allergySymptoms.environmental" placeholder="请输入您的环境过敏症状" class="form-textarea" :rows="2"></textarea>
                      </div>
                    </div>
                  </div>

                  <!-- 接触性过敏 -->
                  <div class="allergy-category" :class="{ expanded: expandedCategories['contact'] }">
                    <div class="category-header" @click="toggleCategory('contact')">
                      <h3 class="category-title">接触性过敏</h3>
                      <span class="expand-icon">{{ expandedCategories['contact'] ? '▼' : '▶' }}</span>
                    </div>
                    <div class="category-content" v-show="expandedCategories['contact']">
                      <div class="allergen-group" v-for="(group, groupKey) in allergenOptions.contact" :key="groupKey">
                        <p class="group-title">{{ group.title }}</p>
                        <div class="checkbox-grid">
                          <div class="checkbox-item" v-for="(item, idx) in group.items" :key="idx">
                            <input type="checkbox" :id="`contact-${groupKey}-${idx}`" :value="item.value" v-model="(selectedAllergens.contact as any)[groupKey]" />
                            <label :for="`contact-${groupKey}-${idx}`">{{ item.label }}</label>
                          </div>
                        </div>
                      </div>
                      <div class="symptom-input">
                        <textarea v-model="allergySymptoms.contact" placeholder="请输入您的接触性过敏症状" class="form-textarea" :rows="2"></textarea>
                      </div>
                    </div>
                  </div>

                  <!-- 昆虫毒液过敏 -->
                  <div class="allergy-category" :class="{ expanded: expandedCategories['insect'] }">
                    <div class="category-header" @click="toggleCategory('insect')">
                      <h3 class="category-title">昆虫毒液过敏</h3>
                      <span class="expand-icon">{{ expandedCategories['insect'] ? '▼' : '▶' }}</span>
                    </div>
                    <div class="category-content" v-show="expandedCategories['insect']">
                      <div class="checkbox-grid">
                        <div class="checkbox-item" v-for="item in allergenOptions.insect" :key="item.value">
                          <input type="checkbox" :id="`insect-${item.value}`" :value="item.value" v-model="selectedAllergens.insect" />
                          <label :for="`insect-${item.value}`">{{ item.label }}</label>
                        </div>
                      </div>
                      <div class="symptom-input">
                        <textarea v-model="allergySymptoms.insect" placeholder="请输入您的昆虫毒液过敏症状" class="form-textarea" :rows="2"></textarea>
                      </div>
                    </div>
                  </div>

                  <!-- 无过敏选项 -->
                  <div class="no-allergy-option">
                    <input type="checkbox" id="no-allergy" v-model="noAllergy" />
                    <label for="no-allergy">无过敏史</label>
                  </div>
                </div>
              </div>
              <div class="form-item">
                <label class="form-label required">主要诊断</label>
                <ion-textarea v-model="formData.layer1.diagnosis" placeholder="请输入您的主要诊断信息" class="form-textarea" :rows="3"></ion-textarea>
              </div>
            </div>
          </div>

          <div v-if="currentStep === 2" class="form-layer layer-yellow">
            <div class="layer-header">
              <h2 class="layer-title">第二层 - 次要关键信息</h2>
              <p class="layer-description">首次使用核心功能前弹窗提示，可跳过</p>
            </div>
            <div class="form-fields">
              <div class="form-item">
                <label class="form-label">既往病史</label>
                <ion-textarea v-model="formData.layer2.medicalHistory" placeholder="请描述您的既往病史" class="form-textarea" :rows="3"></ion-textarea>
              </div>
              <div class="form-item">
                <label class="form-label required">烟酒史</label>
                <div class="two-column-layout">
                  <div class="option-column">
                    <h4 class="column-title">吸烟情况</h4>
                    <div class="radio-group">
                      <div class="radio-item" v-for="option in smokingOptions" :key="option.value">
                        <input type="radio" 
                               :id="`smoking-${option.value}`" 
                               :value="option.value" 
                               v-model="smokingDrinkingData.smoking"
                               @change="clearError('smokingDrinking')" />
                        <label :for="`smoking-${option.value}`">{{ option.label }}</label>
                      </div>
                    </div>
                  </div>
                  <div class="option-column">
                    <h4 class="column-title">饮酒情况</h4>
                    <div class="radio-group">
                      <div class="radio-item" v-for="option in drinkingOptions" :key="option.value">
                        <input type="radio" 
                               :id="`drinking-${option.value}`" 
                               :value="option.value" 
                               v-model="smokingDrinkingData.drinking"
                               @change="clearError('smokingDrinking')" />
                        <label :for="`drinking-${option.value}`">{{ option.label }}</label>
                      </div>
                    </div>
                  </div>
                </div>
                <div v-if="errors.smokingDrinking" class="error-message">请选择吸烟和饮酒情况</div>
              </div>
              <div class="form-item">
                <label class="form-label required">肝肾功能</label>
                <div class="radio-group single-column">
                  <div class="radio-item" v-for="option in liverKidneyOptions" :key="option.value">
                    <input type="radio" 
                           :id="`liverKidney-${option.value}`" 
                           :value="option.value" 
                           v-model="liverKidneyData.condition"
                           @change="clearError('liverKidney')" />
                    <label :for="`liverKidney-${option.value}`">{{ option.label }}</label>
                    <div v-if="option.value === 'other'" class="other-input-container">
                      <input type="text" 
                             v-model="liverKidneyData.otherDescription"
                             :disabled="liverKidneyData.condition !== 'other'"
                             placeholder="请输入其他肝肾疾病的具体情况"
                             class="other-input"
                             @input="clearError('liverKidneyOther')" />
                    </div>
                  </div>
                </div>
                <div v-if="errors.liverKidney" class="error-message">请选择肝肾功能情况</div>
                <div v-if="errors.liverKidneyOther" class="error-message">请输入其他肝肾疾病的具体情况</div>
              </div>
              <div class="form-item">
                <label class="form-label">当前用药</label>
                <ion-textarea v-model="formData.layer2.currentMedication" placeholder="请描述您当前正在服用的药物" class="form-textarea" :rows="3"></ion-textarea>
              </div>
            </div>
          </div>

          <div v-if="currentStep === 3" class="form-layer layer-blue">
            <div class="layer-header">
              <h2 class="layer-title">第三层 - 一般完善信息</h2>
              <p class="layer-description">我的页面长期引导，通过档案完整度激励用户</p>
            </div>
            <div class="form-fields">
              <div class="form-item">
                <label class="form-label">详细症状</label>
                <ion-textarea v-model="formData.layer3.detailedSymptoms" placeholder="请详细描述您的症状" class="form-textarea" :rows="4"></ion-textarea>
              </div>
              <div class="form-item">
                <label class="form-label">家族史</label>
                <ion-textarea v-model="formData.layer3.familyHistory" placeholder="请描述您的家族病史" class="form-textarea" :rows="3"></ion-textarea>
              </div>
              <div class="form-item">
                <label class="form-label">手术史</label>
                <ion-textarea v-model="formData.layer3.surgeryHistory" placeholder="请描述您的手术史" class="form-textarea" :rows="3"></ion-textarea>
              </div>
              <div class="form-item">
                <label class="form-label">社会史</label>
                <ion-textarea v-model="formData.layer3.socialHistory" placeholder="请描述您的社会史" class="form-textarea" :rows="3"></ion-textarea>
              </div>
            </div>
          </div>
        </div>

        <div class="action-buttons">
          <ion-button v-if="currentStep > 1" fill="outline" class="prev-btn" @click="prevStep">上一步</ion-button>
          <ion-button v-if="currentStep < totalSteps" class="next-btn" @click="nextStep">下一步</ion-button>
          <ion-button v-if="currentStep === totalSteps" class="submit-btn" @click="submitForm">提交</ion-button>
        </div>
      </div>
    </ion-content>
  </ion-page>
</template>

<script setup lang="ts">
import { ref, reactive, computed, watch, nextTick } from "vue"
import { useRouter } from "vue-router"
import { IonPage, IonHeader, IonToolbar, IonTitle, IonContent, IonButton, IonTextarea } from "@ionic/vue"
import { healthDataService } from "@/services/healthDataService"

const router = useRouter()

const currentStep = ref(1)
const totalSteps = 3

const progressPercentage = computed(() => {
  return (currentStep.value / totalSteps) * 100
})

// 过敏原选项数据
const allergenOptions = reactive({
  food: {
    main: [
      { label: '牛奶', value: 'milk' },
      { label: '鸡蛋', value: 'egg' },
      { label: '花生', value: 'peanut' },
      { label: '坚果', value: 'nuts' },
      { label: '海鲜-鱼', value: 'fish' },
      { label: '海鲜-虾', value: 'shrimp' },
      { label: '海鲜-蟹', value: 'crab' },
      { label: '海鲜-贝类', value: 'shellfish' },
      { label: '小麦', value: 'wheat' },
      { label: '大豆', value: 'soy' },
      { label: '芝麻', value: 'sesame' }
    ],
    other: [
      { label: '水果-芒果', value: 'mango' },
      { label: '水果-桃子', value: 'peach' },
      { label: '水果-猕猴桃', value: 'kiwi' },
      { label: '水果-草莓', value: 'strawberry' },
      { label: '蔬菜', value: 'vegetables' },
      { label: '肉类-牛肉', value: 'beef' },
      { label: '肉类-羊肉', value: 'lamb' },
      { label: '昆虫蛋白', value: 'insectProtein' }
    ]
  },
  medication: {
    antibiotics: {
      title: '抗生素类',
      items: [
        { label: '青霉素', value: 'penicillin' },
        { label: '头孢菌素', value: 'cephalosporin' },
        { label: '磺胺类', value: 'sulfa' }
      ]
    },
    painkillers: {
      title: '解热镇痛药',
      items: [
        { label: '阿司匹林', value: 'aspirin' },
        { label: '布洛芬', value: 'ibuprofen' },
        { label: '对乙酰氨基酚', value: 'acetaminophen' }
      ]
    },
    anesthetics: {
      title: '麻醉剂',
      items: [
        { label: '普鲁卡因', value: 'procaine' },
        { label: '利多卡因', value: 'lidocaine' }
      ]
    },
    contrast: {
      title: '造影剂',
      items: [
        { label: 'CT造影剂', value: 'ctContrast' },
        { label: 'X光造影剂', value: 'xrayContrast' }
      ]
    },
    biologics: {
      title: '生物制剂',
      items: [
        { label: '胰岛素', value: 'insulin' },
        { label: '疫苗', value: 'vaccine' },
        { label: '血清', value: 'serum' }
      ]
    },
    chineseMedicine: {
      title: '中药/中成药',
      items: [
        { label: '中药注射剂', value: 'chineseInjection' },
        { label: '中药材', value: 'chineseHerbs' },
        { label: '中成药', value: 'chinesePatentMedicine' }
      ]
    }
  },
  environmental: [
    { label: '花粉-树粉', value: 'treePollen' },
    { label: '花粉-草粉', value: 'grassPollen' },
    { label: '花粉-蒿草粉', value: 'mugwortPollen' },
    { label: '尘螨', value: 'dustMite' },
    { label: '动物毛屑-猫', value: 'catDander' },
    { label: '动物毛屑-狗', value: 'dogDander' },
    { label: '霉菌', value: 'mold' },
    { label: '蟑螂', value: 'cockroach' }
  ],
  contact: {
    metals: {
      title: '金属',
      items: [
        { label: '镍（首饰、扣子）', value: 'nickel' },
        { label: '铬', value: 'chromium' },
        { label: '钴', value: 'cobalt' }
      ]
    },
    cosmetics: {
      title: '化妆品/护肤品',
      items: [
        { label: '香料', value: 'fragrance' },
        { label: '防腐剂', value: 'preservative' },
        { label: '染发剂', value: 'hairDye' }
      ]
    },
    latex: {
      title: '乳胶',
      items: [
        { label: '乳胶手套', value: 'latexGloves' },
        { label: '气球', value: 'balloon' }
      ]
    },
    disinfectants: {
      title: '消毒剂',
      items: [
        { label: '碘伏', value: 'iodine' },
        { label: '酒精', value: 'alcohol' }
      ]
    }
  },
  insect: [
    { label: '蜜蜂', value: 'bee' },
    { label: '黄蜂', value: 'wasp' },
    { label: '马蜂', value: 'hornet' },
    { label: '火蚁', value: 'fireAnt' }
  ]
})

// 选中的过敏原 - 添加更具体的类型定义
interface FoodAllergens {
  main: string[];
  other: string[];
}

interface MedicationAllergens {
  antibiotics: string[];
  painkillers: string[];
  anesthetics: string[];
  contrast: string[];
  biologics: string[];
  chineseMedicine: string[];
}

interface ContactAllergens {
  metals: string[];
  cosmetics: string[];
  latex: string[];
  disinfectants: string[];
}

interface SelectedAllergensType {
  food: FoodAllergens;
  medication: MedicationAllergens;
  environmental: string[];
  contact: ContactAllergens;
  insect: string[];
}

const selectedAllergens = reactive<SelectedAllergensType>({
  food: { main: [], other: [] },
  medication: {
    antibiotics: [],
    painkillers: [],
    anesthetics: [],
    contrast: [],
    biologics: [],
    chineseMedicine: []
  },
  environmental: [],
  contact: {
    metals: [],
    cosmetics: [],
    latex: [],
    disinfectants: []
  },
  insect: []
})

// 过敏症状描述
const allergySymptoms = reactive({
  food: '',
  medication: '',
  environmental: '',
  contact: '',
  insect: ''
})

// 无过敏史选项
const noAllergy = ref(false)

// 展开的分类
const expandedCategories = reactive({
  food: false,
  medication: true, // 药物过敏默认展开
  environmental: false,
  contact: false,
  insect: false
})

// 切换分类展开状态
const toggleCategory = (category: keyof typeof expandedCategories) => {
  if (category === 'medication') return // 药物过敏分类不能折叠
  expandedCategories[category] = !expandedCategories[category]
}

// 监听无过敏史选项 - 增强类型安全和错误处理
watch(noAllergy, (newValue) => {
  try {
    if (newValue) {
      // 重置所有选中的过敏原
      // 直接重置为初始状态，避免类型问题
      selectedAllergens.food.main = [];
      selectedAllergens.food.other = [];
      
      selectedAllergens.medication.antibiotics = [];
      selectedAllergens.medication.painkillers = [];
      selectedAllergens.medication.anesthetics = [];
      selectedAllergens.medication.contrast = [];
      selectedAllergens.medication.biologics = [];
      selectedAllergens.medication.chineseMedicine = [];
      
      selectedAllergens.environmental = [];
      
      selectedAllergens.contact.metals = [];
      selectedAllergens.contact.cosmetics = [];
      selectedAllergens.contact.latex = [];
      selectedAllergens.contact.disinfectants = [];
      
      selectedAllergens.insect = [];
      
      // 重置所有过敏症状描述
      allergySymptoms.food = '';
      allergySymptoms.medication = '';
      allergySymptoms.environmental = '';
      allergySymptoms.contact = '';
      allergySymptoms.insect = '';
    }
  } catch (error) {
    console.error('重置过敏信息时出错:', error)
  }
})

// 生成过敏史文本摘要（用于保存到formData）
  const generateAllergySummary = (): string => {
    if (noAllergy.value) {
      return '无过敏史'
    }
    
    const summaries: string[] = []
    const categoryNames = {
      food: '食物过敏',
      medication: '药物过敏',
      environmental: '环境过敏',
      contact: '接触性过敏',
      insect: '昆虫毒液过敏'
    }
    
    // 处理食物过敏
    const foodItems: string[] = []
    if (selectedAllergens.food.main.length > 0) {
      selectedAllergens.food.main.forEach(value => {
        const item = allergenOptions.food.main.find(i => i.value === value);
        if (item) foodItems.push(item.label);
      });
    }
    if (selectedAllergens.food.other.length > 0) {
      selectedAllergens.food.other.forEach(value => {
        const item = allergenOptions.food.other.find(i => i.value === value);
        if (item) foodItems.push(item.label);
      });
    }
    if (foodItems.length > 0) {
      let summary = `${categoryNames.food}: ${foodItems.join('、')}`
      if (allergySymptoms.food) {
        summary += `。症状：${allergySymptoms.food}`
      }
      summaries.push(summary)
    }
    
    // 处理药物过敏
    const medicationItems: string[] = []
    Object.keys(selectedAllergens.medication).forEach(subCategory => {
      const subItems = selectedAllergens.medication[subCategory as keyof typeof selectedAllergens.medication];
      if (subItems.length > 0 && allergenOptions.medication[subCategory as keyof typeof allergenOptions.medication]) {
        const items = allergenOptions.medication[subCategory as keyof typeof allergenOptions.medication].items;
        subItems.forEach((value: string) => {
          const item = items.find(i => i.value === value);
          if (item) medicationItems.push(item.label);
        });
      }
    });
    if (medicationItems.length > 0) {
      let summary = `${categoryNames.medication}: ${medicationItems.join('、')}`
      if (allergySymptoms.medication) {
        summary += `。症状：${allergySymptoms.medication}`
      }
      summaries.push(summary)
    }
    
    // 处理环境过敏
    const environmentalItems: string[] = []
    if (selectedAllergens.environmental.length > 0) {
      selectedAllergens.environmental.forEach(value => {
        const item = allergenOptions.environmental.find(i => i.value === value);
        if (item) environmentalItems.push(item.label);
      });
    }
    if (environmentalItems.length > 0) {
      let summary = `${categoryNames.environmental}: ${environmentalItems.join('、')}`
      if (allergySymptoms.environmental) {
        summary += `。症状：${allergySymptoms.environmental}`
      }
      summaries.push(summary)
    }
    
    // 处理接触性过敏
    const contactItems: string[] = []
    Object.keys(selectedAllergens.contact).forEach(subCategory => {
      const subItems = selectedAllergens.contact[subCategory as keyof typeof selectedAllergens.contact];
      if (subItems.length > 0 && allergenOptions.contact[subCategory as keyof typeof allergenOptions.contact]) {
        const items = allergenOptions.contact[subCategory as keyof typeof allergenOptions.contact].items;
        subItems.forEach((value: string) => {
          const item = items.find(i => i.value === value);
          if (item) contactItems.push(item.label);
        });
      }
    });
    if (contactItems.length > 0) {
      let summary = `${categoryNames.contact}: ${contactItems.join('、')}`
      if (allergySymptoms.contact) {
        summary += `。症状：${allergySymptoms.contact}`
      }
      summaries.push(summary)
    }
    
    // 处理昆虫过敏
    const insectItems: string[] = []
    if (selectedAllergens.insect.length > 0) {
      selectedAllergens.insect.forEach(value => {
        const item = allergenOptions.insect.find(i => i.value === value);
        if (item) insectItems.push(item.label);
      });
    }
    if (insectItems.length > 0) {
      let summary = `${categoryNames.insect}: ${insectItems.join('、')}`
      if (allergySymptoms.insect) {
        summary += `。症状：${allergySymptoms.insect}`
      }
      summaries.push(summary)
    }
    
    return summaries.join('；') || '未选择过敏原'
  }

// 烟酒史选项
const smokingOptions = [
  { label: '偶尔吸烟，平均每周少于1支', value: 'occasional' },
  { label: '少量吸烟，平均每天1-3支', value: 'light' },
  { label: '中度吸烟，平均每天半包', value: 'moderate' },
  { label: '重度吸烟，平均每天一包及以上', value: 'heavy' },
  { label: '从不吸烟（或近12个月内未吸烟）', value: 'never' },
  { label: '已经戒烟（过去吸烟，但12个月内未吸烟）', value: 'quit' }
]

const drinkingOptions = [
  { label: '从不饮酒（或近12个月内未饮酒）', value: 'never' },
  { label: '已戒酒（过去曾饮酒，但近12个月内未饮用）', value: 'quit' },
  { label: '每月饮酒1-5次', value: 'monthly' },
  { label: '每周饮酒1-5次', value: 'weekly' },
  { label: '几乎每天饮酒', value: 'daily' }
]

// 肝肾功能选项
const liverKidneyOptions = [
  { label: '近期检查无异常', value: 'normal' },
  { label: '脂肪肝', value: 'fatty' },
  { label: '肝炎（如甲肝、乙肝、丙肝等）', value: 'hepatitis' },
  { label: '肝硬化', value: 'cirrhosis' },
  { label: '肾功能不全/肾衰竭', value: 'kidneyFailure' },
  { label: '肾炎/肾小球肾炎', value: 'nephritis' },
  { label: '其他肝肾疾病（请注明）', value: 'other' },
  { label: '无检查不清楚', value: 'unknown' }
]

// 烟酒史和肝肾功能选择结果
const smokingDrinkingData = reactive({
  smoking: '',
  drinking: ''
})

const liverKidneyData = reactive({
  condition: '',
  otherDescription: ''
})

// 错误状态
const errors = reactive({
  smokingDrinking: false,
  liverKidney: false,
  liverKidneyOther: false
})

// 表单数据
const formData = reactive({
  layer1: { allergy: '', diagnosis: '' },
  layer2: { medicalHistory: '', smokingDrinking: '', liverKidney: '', currentMedication: '' },
  layer3: { detailedSymptoms: '', familyHistory: '', surgeryHistory: '', socialHistory: '' }
})

// 清除错误状态
const clearError = (errorType: keyof typeof errors) => {
  errors[errorType] = false
}

// 生成烟酒史摘要
const generateSmokingDrinkingSummary = (): string => {
  const smoking = smokingOptions.find(opt => opt.value === smokingDrinkingData.smoking)?.label || ''
  const drinking = drinkingOptions.find(opt => opt.value === smokingDrinkingData.drinking)?.label || ''
  return `吸烟: ${smoking}\n饮酒: ${drinking}`
}

// 生成肝肾功能摘要
const generateLiverKidneySummary = (): string => {
  const condition = liverKidneyOptions.find(opt => opt.value === liverKidneyData.condition)?.label || ''
  if (liverKidneyData.condition === 'other' && liverKidneyData.otherDescription) {
    return `${condition}: ${liverKidneyData.otherDescription}`
  }
  return condition
}

const nextStep = async () => {
  try {
    // 验证当前步骤的必填字段
    if (currentStep.value === 1) {
      // 生成过敏史摘要
      const allergySummary = generateAllergySummary()
      formData.layer1.allergy = allergySummary
      
      // 检查药物过敏信息（重要安全信息）
      const hasMedicationAllergies = Object.keys(selectedAllergens.medication).some(
        subCategory => selectedAllergens.medication[subCategory as keyof typeof selectedAllergens.medication].length > 0
      )
      
      if (!noAllergy.value && !hasMedicationAllergies && !allergySymptoms.medication) {
        if (!confirm('您还未填写药物过敏信息，这对医疗安全至关重要。确定跳过吗？')) {
          return
        }
      }
      
      // 验证主要诊断必填
      if (!formData.layer1.diagnosis.trim()) {
        alert('请填写主要诊断');
        return;
      }
    } else if (currentStep.value === 2) {
      // 清除之前的错误状态
      errors.smokingDrinking = false
      errors.liverKidney = false
      errors.liverKidneyOther = false
      
      // 验证烟酒史必填
      if (!smokingDrinkingData.smoking || !smokingDrinkingData.drinking) {
        errors.smokingDrinking = true
        await nextTick()
        window.scrollTo({ top: 0, behavior: 'smooth' })
        alert('请选择吸烟和饮酒情况')
        return
      }
      
      // 验证肝肾功能必填
      if (!liverKidneyData.condition) {
        errors.liverKidney = true
        await nextTick()
        window.scrollTo({ top: 0, behavior: 'smooth' })
        alert('请选择肝肾功能情况')
        return
      }
      
      // 如果选择了其他肝肾疾病，验证描述是否填写
      if (liverKidneyData.condition === 'other' && !liverKidneyData.otherDescription.trim()) {
        errors.liverKidneyOther = true
        await nextTick()
        window.scrollTo({ top: 0, behavior: 'smooth' })
        alert('请输入其他肝肾疾病的具体情况')
        return
      }
      
      // 更新表单数据
      formData.layer2.smokingDrinking = generateSmokingDrinkingSummary()
      formData.layer2.liverKidney = generateLiverKidneySummary()
    }
    
    if (currentStep.value < totalSteps) {
      currentStep.value++;
      // 切换步骤后滚动到页面顶部
      await nextTick();
      window.scrollTo({ top: 0, behavior: 'smooth' });
    }
  } catch (error) {
    console.error('切换步骤时出错:', error);
    alert('操作失败，请重试');
  }
}

const prevStep = async () => {
  try {
    if (currentStep.value > 1) {
      currentStep.value--;
      // 切换步骤后滚动到页面顶部
      await nextTick();
      window.scrollTo({ top: 0, behavior: 'smooth' });
    }
  } catch (error) {
    console.error('返回上一步时出错:', error);
  }
}

const submitForm = async () => {
  try {
    // 最终验证：确保第一层核心数据已填写
    if (!formData.layer1.allergy || !formData.layer1.diagnosis.trim()) {
      alert('请完整填写核心必填信息后再提交');
      return;
    }
    
    // 确保第二层必填字段已填写
    if (currentStep.value === totalSteps && totalSteps >= 2) {
      // 如果已到最后一步且包含第二层，验证烟酒史和肝肾功能
      if (!smokingDrinkingData.smoking || !smokingDrinkingData.drinking) {
        alert('请完整填写烟酒史信息');
        currentStep.value = 2
        window.scrollTo({ top: 0, behavior: 'smooth' })
        return
      }
      
      if (!liverKidneyData.condition) {
        alert('请完整填写肝肾功能信息');
        currentStep.value = 2
        window.scrollTo({ top: 0, behavior: 'smooth' })
        return
      }
      
      if (liverKidneyData.condition === 'other' && !liverKidneyData.otherDescription.trim()) {
        alert('请填写其他肝肾疾病的具体情况');
        currentStep.value = 2
        window.scrollTo({ top: 0, behavior: 'smooth' })
        return
      }
      
      // 更新表单数据
      formData.layer2.smokingDrinking = generateSmokingDrinkingSummary()
      formData.layer2.liverKidney = generateLiverKidneySummary()
    }
    
    // 保存健康数据到本地存储
    await healthDataService.saveHealthData(formData)
    
    console.log('问卷数据已保存:', formData)
    
    // 显示成功提示
    alert('问卷提交成功！健康信息已保存到个人资料页面。')
    
    // 跳转到个人资料页面
    router.push('/tabs/profile')
  } catch (error) {
    console.error('保存问卷数据失败:', error)
    alert('保存失败，请重试')
  }
}

const goBack = () => {
  try {
    // 检查是否有未保存的数据
    const hasUnsavedData = formData.layer1.diagnosis.trim() || 
                         Object.values(selectedAllergens).some(category => {
                           if (Array.isArray(category)) return category.length > 0;
                           return Object.values(category).some(subCategory => 
                             Array.isArray(subCategory) && subCategory.length > 0
                           );
                         });
    
    if (hasUnsavedData) {
      if (!confirm('您有未保存的信息，确定要离开吗？')) {
        return;
      }
    }
    
    router.back();
  } catch (error) {
    console.error('返回上一页时出错:', error);
  }
}
</script>

<style scoped>
.custom-header {
  --background: #ffffff;
  --color: #000000;
}

.back-btn {
  --color: #666666;
  margin-left: 10px;
}

.back-icon {
  width: 20px;
  height: 20px;
}

.page-title {
  font-size: 18px;
  font-weight: 600;
  color: #dc2626;
  text-align: center;
}

.questionnaire-content {
  --background: #f5f5f5;
}

.questionnaire-container {
  padding: 20px;
  max-width: 1200px;
  margin: 0 auto;
}

.progress-section {
  margin-bottom: 20px;
}

.progress-bar {
  width: 100%;
  height: 8px;
  background-color: #e5e7eb;
  border-radius: 4px;
  overflow: hidden;
  margin-bottom: 10px;
}

.progress-fill {
  height: 100%;
  background: linear-gradient(90deg, #dc2626, #f59e0b, #3b82f6);
  transition: width 0.3s ease;
}

.progress-text {
  text-align: center;
  font-size: 14px;
  color: #666666;
}

.form-container {
  background: #ffffff;
  border: 3px solid #3b82f6;
  border-radius: 12px;
  padding: 20px;
  margin-bottom: 20px;
  min-height: 400px;
  transition: border-color 0.3s ease;
}

.layer-red {
  border-color: #dc2626 !important;
}

.layer-yellow {
  border-color: #f59e0b !important;
}

.layer-blue {
  border-color: #3b82f6 !important;
}

.layer-header {
  margin-bottom: 20px;
  text-align: center;
}

.layer-title {
  font-size: 20px;
  font-weight: 600;
  margin: 0 0 8px 0;
}

.layer-description {
  font-size: 14px;
  color: #666666;
  margin: 0;
}

.layer-red .layer-title {
  color: #dc2626;
}

.layer-yellow .layer-title {
  color: #f59e0b;
}

.layer-blue .layer-title {
  color: #3b82f6;
}

.form-fields {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.form-item {
  display: flex;
  flex-direction: column;
}

.form-label {
  font-size: 16px;
  font-weight: 500;
  color: #333333;
  margin-bottom: 8px;
}

.form-label.required::after {
  content: ' *';
  color: #dc2626;
}

.form-input {
  --background: #ffffff;
  --color: #333333;
  --border-radius: 8px;
  --border-width: 1px;
  --border-color: #d1d5db;
  --padding-start: 12px;
  --padding-end: 12px;
  height: 48px;
}

.form-textarea {
  --background: #ffffff;
  --color: #333333;
  --border-radius: 8px;
  --border-width: 1px;
  --border-color: #d1d5db;
  --padding-start: 12px;
  --padding-end: 12px;
  width:100%;
  box-sizing: border-box;
}

.action-buttons {
  display: flex;
  justify-content: space-between;
  gap: 15px;
  margin-top: 20px;
  width: 100%;
}

.prev-btn {
  --border-color: #6b7280;
  --color: #6b7280;
  --border-radius: 8px;
  flex: 1;
  height: 48px;
  transition: all 0.3s ease;
}

.prev-btn:hover {
  --background: rgba(107, 114, 128, 0.1);
}

.next-btn {
  --background: #3b82f6;
  --color: #ffffff;
  --border-radius: 8px;
  flex: 1;
  height: 48px;
  transition: all 0.3s ease;
}

.next-btn:hover {
  --background: #2563eb;
}

.submit-btn {
  --background: #dc2626;
  --color: #ffffff;
  --border-radius: 8px;
  flex: 1;
  height: 48px;
  font-weight: 600;
  transition: all 0.3s ease;
}

.submit-btn:hover {
  --background: #b91c1c;
}

/* 过敏史模块样式 */
.allergy-container {
  margin-top: 10px;
}

.allergy-category {
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  margin-bottom: 12px;
  overflow: hidden;
  transition: all 0.3s ease;
}

.allergy-category.medication-allergy {
  border: 2px solid #dc2626;
  background-color: rgba(220, 38, 38, 0.05);
}

.category-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 16px;
  background-color: #f9fafb;
  cursor: pointer;
  transition: background-color 0.2s ease;
}

.allergy-category.medication-allergy .category-header {
  background-color: rgba(220, 38, 38, 0.1);
}

.category-header:hover {
  background-color: #f3f4f6;
}

.allergy-category.medication-allergy .category-header:hover {
  background-color: rgba(220, 38, 38, 0.15);
}

.category-title {
  font-size: 16px;
  font-weight: 600;
  color: #333333;
  margin: 0;
}

.warning-tag {
  background-color: #dc2626;
  color: white;
  padding: 2px 8px;
  border-radius: 12px;
  font-size: 12px;
  margin-left: 8px;
  font-weight: normal;
}

.expand-icon {
  color: #666666;
  font-size: 14px;
}

.category-content {
  padding: 16px;
}

.warning-message {
  background-color: rgba(220, 38, 38, 0.1);
  border: 1px solid rgba(220, 38, 38, 0.3);
  border-radius: 6px;
  padding: 10px;
  margin-bottom: 16px;
  font-size: 14px;
  color: #b91c1c;
  font-weight: 500;
}

.allergen-group {
  margin-bottom: 16px;
}

.group-title {
  font-size: 14px;
  font-weight: 600;
  color: #4b5563;
  margin: 0 0 10px 0;
}

.checkbox-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 10px;
  margin-bottom: 12px;
  /* 确保网格项不会被过长的文本破坏布局 */
  word-wrap: break-word;
}

.checkbox-item {
  display: flex;
  align-items: center;
  font-size: 14px;
}

.checkbox-item input[type="checkbox"] {
  margin-right: 8px;
  width: 16px;
  height: 16px;
  accent-color: #3b82f6;
}

.allergy-category.medication-allergy .checkbox-item input[type="checkbox"] {
  accent-color: #dc2626;
}

.checkbox-item label {
  cursor: pointer;
  color: #374151;
}

.symptom-input {
  margin-top: 12px;
}

.symptom-textfield {
  width: 100%;
  padding: 10px 12px;
  border: 1px solid #d1d5db;
  border-radius: 6px;
  font-size: 14px;
  color: #374151;
  box-sizing: border-box;
  /* 增强输入体验 */
  transition: border-color 0.2s ease, box-shadow 0.2s ease;
}

.symptom-textfield:focus {
  outline: none;
  border-color: #3b82f6;
  box-shadow: 0 0 0 3px rgba(59, 130, 246, 0.1);
}

.allergy-category.medication-allergy .symptom-textfield:focus {
  border-color: #dc2626;
  box-shadow: 0 0 0 3px rgba(220, 38, 38, 0.1);
}

.no-allergy-option {
  display: flex;
  align-items: center;
  margin-top: 20px;
  padding: 12px;
  background-color: #f9fafb;
  border-radius: 8px;
  border: 1px solid #e5e7eb;
}

.no-allergy-option input[type="checkbox"] {
  margin-right: 8px;
  width: 18px;
  height: 18px;
  accent-color: #3b82f6;
}

.no-allergy-option label {
  cursor: pointer;
  font-size: 16px;
  font-weight: 500;
  color: #374151;
}

/* 两列布局样式 */
.two-column-layout {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 20px;
  margin-top: 10px;
}

.option-column {
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  padding: 16px;
  background-color: #f9fafb;
}

.column-title {
  font-size: 16px;
  font-weight: 600;
  color: #333333;
  margin: 0 0 12px 0;
}

/* 单选组样式 */
.radio-group {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.radio-group.single-column {
  margin-top: 10px;
}

.radio-item {
  display: flex;
  flex-direction: column;
  position: relative;
  padding: 10px;
  border: 1px solid #e5e7eb;
  border-radius: 6px;
  transition: all 0.2s ease;
}

.radio-item:hover {
  background-color: #f3f4f6;
  border-color: #d1d5db;
}

.radio-item input[type="radio"] {
  position: absolute;
  top: 12px;
  left: 12px;
  margin: 0;
  width: 16px;
  height: 16px;
}

.radio-item label {
  margin-left: 24px;
  font-size: 14px;
  color: #374151;
  cursor: pointer;
  transition: color 0.2s ease;
}

.radio-item:hover label {
  color: #1f2937;
}

.radio-item input[type="radio"]:checked + label {
  font-weight: 500;
  color: #3b82f6;
}

/* 其他输入框样式 */
.other-input-container {
  margin-top: 8px;
  margin-left: 24px;
}

.other-input {
  width: 100%;
  padding: 8px 12px;
  margin-top: 4px;
  border: 1px solid #d1d5db;
  border-radius: 6px;
  font-size: 14px;
  color: #374151;
  background-color: #ffffff;
  box-sizing: border-box;
  transition: border-color 0.2s ease, box-shadow 0.2s ease;
}

.other-input:disabled {
  background-color: #f9fafb;
  color: #9ca3af;
  cursor: not-allowed;
}

.other-input:focus {
  outline: none;
  border-color: #3b82f6;
  box-shadow: 0 0 0 3px rgba(59, 130, 246, 0.1);
}

/* 错误信息样式 */
.error-message {
  margin-top: 8px;
  font-size: 14px;
  color: #dc2626;
  font-weight: 500;
}

/* 响应式调整 */
@media (max-width: 768px) {
  .two-column-layout {
    grid-template-columns: 1fr;
  }
  
  .checkbox-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 480px) {
  .radio-item label {
    font-size: 13px;
  }
  
  .other-input {
    font-size: 13px;
    padding: 6px 10px;
  }
}
</style>
