<template>
  <ion-page>
    <ion-header class="custom-header">
      <ion-toolbar>
        <ion-buttons slot="start">
          <ion-back-button default-href="/rational-medication"></ion-back-button>
        </ion-buttons>
        <ion-title class="app-title">{{ categoryName }}</ion-title>
      </ion-toolbar>
    </ion-header>
    
    <ion-content class="custom-content" :fullscreen="false" :scroll-y="true" :scroll-events="true">
      <div class="container">
        <!-- 类别详情卡片 -->
        <ion-card class="category-info-card">
          <ion-card-content class="category-info-content">
            <div class="category-icon-large">
              <!-- 当有自定义图片时显示图片，否则显示图标 -->
              <img v-if="categoryImage" :src="categoryImage" class="custom-category-image" />
              <ion-icon v-else :icon="categoryIcon" :style="{ color: categoryColor }"></ion-icon>
            </div>
            <div class="category-details">
              <h2 class="category-title-large">{{ categoryName }}</h2>
              <p class="category-description">{{ categoryDescription }}</p>
              <div class="category-stats">
                <div class="stat-item">
                  <span class="stat-number">{{ subcategories.length }}</span>
                  <span class="stat-label">子类别</span>
                </div>
                <div class="stat-item">
                  <span class="stat-number">{{ totalDrugs }}</span>
                  <span class="stat-label">相关药物</span>
                </div>
              </div>
            </div>
          </ion-card-content>
        </ion-card>
        
        <!-- 搜索栏 -->
        <div class="search-container">
          <ion-searchbar
            v-model="searchQuery"
            placeholder="搜索子类别"
            animated
            show-cancel-button="never"
            class="custom-searchbar"
          ></ion-searchbar>
        </div>
        
        <!-- 子类别列表 -->
        <div class="subcategories-section">
          <div class="category-container">
            <!-- 子类别列表 -->
            <div 
              v-for="subcategory in filteredSubcategories" 
              :key="subcategory.id"
              class="subcategory-wrapper"
            >
              <!-- 有子类别的项目显示为下拉菜单 -->
              <div v-if="subcategory.subcategories && subcategory.subcategories.length > 0" class="dropdown-container">
                <ion-item 
                  button
                  @click="toggleDropdown(subcategory.id)"
                  class="subcategory-item dropdown-trigger"
                >
                  <ion-icon :icon="medical" slot="start" class="subcategory-icon"></ion-icon>
                  <ion-label class="subcategory-label">{{ subcategory.name }}</ion-label>
                  <ion-icon 
                    :icon="expandedDropdowns[subcategory.id] ? chevronUp : chevronDown" 
                    slot="end" 
                    class="arrow-icon"
                  ></ion-icon>
                </ion-item>
                
                <!-- 下拉菜单内容 -->
                <div v-if="expandedDropdowns[subcategory.id]" class="dropdown-content">
                  <ion-item
                    v-for="subSubcategory in subcategory.subcategories"
                    :key="subSubcategory.id"
                    button
                    @click="onSubSubcategoryClick(subSubcategory)"
                    class="sub-subcategory-item"
                  >
                    <ion-icon :icon="medical" slot="start" class="sub-subcategory-icon"></ion-icon>
                    <ion-label class="sub-subcategory-label">{{ subSubcategory.name }}</ion-label>
                  </ion-item>
                </div>
              </div>
              
              <!-- 没有子类别的项目显示为直接点击项 -->
              <ion-item 
                v-else
                button
                @click="onSubcategoryClick(subcategory)"
                class="subcategory-item"
              >
                <ion-icon :icon="medical" slot="start" class="subcategory-icon"></ion-icon>
                <ion-label class="subcategory-label">{{ subcategory.name }}</ion-label>
                <ion-icon 
                  :icon="chevronForward" 
                  slot="end" 
                  class="arrow-icon"
                ></ion-icon>
              </ion-item>
            </div>
          </div>
        </div>
      </div>
    </ion-content>
  </ion-page>
</template>

<script setup lang="ts">
import { 
  IonPage, 
  IonHeader, 
  IonToolbar, 
  IonTitle, 
  IonContent, 
  IonList, 
  IonItem, 
  IonIcon, 
  IonLabel,
  IonBackButton,
  IonButtons,
  IonCard,
  IonCardContent,
  IonSearchbar
} from "@ionic/vue";
import { 
  chevronForward, 
  chevronDown,
  chevronUp, 
  medical,
  heart,
  flask,
  eye,
  ear,
  alertCircle,
  shield,
  nutrition
} from "ionicons/icons";
import digestiveSystemImage from '@/picture/digestivesystem.png';
import diabetesImage from '@/picture/diabetes.png';
import skinImage from '@/picture/skin.png';
import urinarySystemImage from '@/picture/urinarysystem.png';
import bloodSystemImage from '@/picture/bloodsystem.png';
import heartSystemImage from '@/picture/heartsystem.png';
import hormoneImage from '@/picture/hormone.png';
import earListenImage from '@/picture/ear-listen.png';
import muscleImage from '@/picture/muscle.png';
import tumorImage from '@/picture/tumor.png';
import breathSystemImage from '@/picture/breathsystem.png';
import eyeImage from '@/picture/eye.png';
import immunologyImage from '@/picture/immunology.png';
import antidoteImage from '@/picture/antidote.png';
import vitaminImage from '@/picture/vitamin.png';
import anthelminticImage from '@/picture/anthelmintic.png';
import { computed, onMounted, ref, watch, onBeforeUnmount, nextTick } from "vue";
import { useRoute, useRouter } from "vue-router";

interface Subcategory {
  id: string;
  name: string;
  description?: string;
  icon?: any;
  drugCount?: number;
  subcategories?: Subcategory[];
}

const route = useRoute();
const router = useRouter();
const searchQuery = ref('');
const categoryDescription = ref('');
const categoryIcon = ref<any>(medical);
const categoryColor = ref('#667eea');
const categoryImage = ref<string | null>(null);
const expandedDropdowns = ref<Record<string, boolean>>({});


onMounted(() => {
  // 更新类别图标和颜色
  if (route.params.categoryId && categoryDetails[route.params.categoryId as string]) {
    const categoryId = route.params.categoryId as string;
    categoryDescription.value = categoryDetails[categoryId].description;
    categoryIcon.value = categoryDetails[categoryId].icon;
    categoryColor.value = categoryDetails[categoryId].color;
    categoryImage.value = categoryDetails[categoryId].image || null;
  }
});

// 类别描述和图标映射
const categoryDetails: Record<string, { description: string, icon: any, color: string, image?: string }> = {
  digestive: { 
    description: '用于治疗胃肠道疾病的药物，包括抗溃疡、助消化、止吐、止泻等药物，帮助维护消化系统健康。', 
    icon: medical, 
    color: '#667eea',
    image: digestiveSystemImage
  },
  diabetes: { 
    description: '控制血糖水平的药物，包括胰岛素和口服降糖药，用于治疗糖尿病及其并发症。', 
    icon: medical, 
    color: '#764ba2',
    image: diabetesImage
  },
  vitamins: { 
    description: '补充人体所需维生素和矿物质的制剂，维持正常生理功能，预防和治疗营养缺乏症。', 
    icon: nutrition, 
    color: '#f093fb',
    image: vitaminImage
  },
  blood: { 
    description: '用于治疗血液系统疾病的药物，如抗贫血药、抗凝药、溶栓药等。', 
    icon: medical, 
    color: '#f5576c',
    image: bloodSystemImage
  },
  cardiovascular: { 
    description: '用于治疗心脏和血管疾病的药物，包括抗高血压药、抗心律失常药、强心药等。', 
    icon: heart, 
    color: '#4facfe',
    image: heartSystemImage
  },
  dermatology: {
    description: '用于治疗各种皮肤疾病的药物，包括抗炎药、抗真菌药、抗过敏药等外用和口服制剂。', 
    icon: medical, 
    image: skinImage,
    color: '#43e97b' 
  },
  genitourinary: { 
    description: '用于治疗泌尿生殖系统疾病和调节性激素的药物，包括利尿剂、抗菌药、激素替代治疗等。', 
    icon: medical, 
    image: urinarySystemImage,
    color: '#38f9d7' 
  },
  hormone: { 
    description: '全身激素制剂指通过口服、注射或吸入等途径给药后，经血液循环广泛分布于全身各组织器官，发挥系统性作用的激素类药物，排除性激素和胰岛素。其核心特征为调节多系统生理功能，包括代谢、免疫、电解质平衡等。', 
    icon: flask, 
    color: '#ff6b6b',
    image: hormoneImage
  },
  antiinfective: { 
    description: '用于治疗细菌、病毒、真菌、寄生虫等感染的药物，包括抗生素、抗病毒药、抗真菌药等。', 
    icon: medical, 
    color: '#4ecdc4' 
  },
  immuneserum: { 
    description: '增强免疫力的生物制品，包括免疫球蛋白、抗毒素、疫苗等。', 
    icon: shield, 
    color: '#1a535c',
    image: immunologyImage
  },
  antineoplastic: { 
    description: '用于治疗恶性肿瘤和调节免疫系统的药物，包括化疗药物、靶向药物、免疫治疗药物等。', 
    icon: alertCircle, 
    color: '#ff9f1c',
    image: tumorImage
  },
  musculoskeletal: { 
    description: '用于治疗骨骼肌肉系统疾病的药物，包括抗炎镇痛药、抗骨质疏松药、肌肉松弛剂等。', 
    icon: medical, 
    color: '#ff7ba9',
    image: muscleImage
  },
  antiparasitic: { 
    description: '用于治疗寄生虫感染的药物，包括抗蠕虫药、抗疟药、抗阿米巴药等。', 
    icon: medical, 
    color: '#a2d2ff',
    image: anthelminticImage
  },
  respiratory: { 
    description: '用于治疗呼吸系统疾病的药物，包括平喘药、祛痰药、镇咳药、抗炎药等。', 
    icon: medical, 
    color: '#bde0fe',
    image: breathSystemImage 
  },
  ophthalmic: { 
    description: '用于治疗眼部疾病的药物，包括抗生素滴眼液、抗病毒眼膏、青光眼用药等。', 
    icon: eye, 
    color: '#ffafcc',
    image: eyeImage 
  },
  otologic: { 
    description: '用于治疗耳部疾病的药物，包括抗生素滴耳液、糖皮质激素、抗真菌药等。', 
    icon: ear, 
    image: earListenImage,
    color: '#cdb4db' 
  },
  antidote: { 
    description: '用于解毒和营养补充的药物，包括特效解毒药、营养支持用药等。', 
    icon: medical, 
    color: '#ffc8dd',
    image: antidoteImage
  }
};

// 药品分类数据
const drugCategories = {
  // 消化系统药物
  digestive: {
    name: "消化系统药物",
    subcategories: [
      { id: "anti-peptic ulcer", name: "抗消化性溃疡病", subcategories: [
        { id: "antacid", name: "抗酸药" },
        { id: "h2-receptor-antagonist", name: "H2受体阻断药" },
        { id: "proton-pump-inhibitor", name: "质子泵抑制药" },
        { id: "gastric-mucosa-protective", name: "胃黏膜保护药" },
        { id: "prostaglandin", name: "前列腺素类" },
        { id: "other-ulcer", name: "其他" }
      ]},
      { id: "digestive-aid", name: "助消化药" },
      { id: "gastrointestinal-antispasmodic", name: "胃肠解痉药" },
      { id: "prokinetic-antiemetic", name: "促肠胃动力药和止吐药催吐药" },
      { id: "antidiarrheal-laxative", name: "止泻药与泻药" },
      { id: "intestinal-microecology", name: "肠道微生态药" },
      { id: "hepatobiliary-disease", name: "治疗肝胆疾病药", subcategories: [
        { id: "hepaticencephalopathy", name: "治肝性脑疾病药" },
        { id: "hepatitis-adjuvant", name: "治疗肝炎辅助药" },
        { id: "choleretic", name: "利胆药" }
      ]},
      { id: "pancreatitis-therapy", name: "治疗胰腺炎药" },
      { id: "other-digestive", name: "其他" },
      { id: "oral-preparation", name: "口腔制剂" }
    ]
  },
  
  // 糖尿病药物
  diabetes: {
    name: "糖尿病药物",
    subcategories: [
      { 
        id: "insulin", 
        name: "胰岛素及其类似物",
        subcategories: [
          { id: "short-acting-insulin", name: "短效胰岛素及其类似物" },
          { id: "intermediate-acting-insulin", name: "中效胰岛素及其类似物" },
          { id: "premixed-insulin", name: "预混胰岛素及其类似物" }
        ]
      },
      { 
        id: "oral-hypoglycemic", 
        name: "口服降血糖药",
        subcategories: [
          { id: "biguanides", name: "双胍类" },
          { id: "sulfonylureas", name: "磺酰脲类衍生物" },
          { id: "alpha-glucosidase-inhibitors", name: "α-葡萄糖苷酶抑制剂" },
          { id: "thiazolidinediones", name: "噻唑啉二酮类" },
          { id: "dpp4-inhibitors", name: "二肽基肽酶-4(DPP-4)抑制剂" },
          { id: "other-oral-hypoglycemic", name: "其他" }
        ]
      }
    ]
  },
  
  // 维生素及微量元素补充剂
  vitamins: {
    name: "维生素及微量元素补充剂",
    subcategories: [
      { id: "vitamins", name: "维生素" },
      { id: "minerals", name: "矿物质补充剂" }
    ]
  },
  
  // 血液和造血系统药物
  blood: {
    name: "血液和造血系统药物",
    subcategories: [
      { id: "antithrombotic", name: "抗血栓形成药" },
      { id: "antihemorrhagic", name: "抗出血药", subcategories: [
        { id: "antifibrinolytic", name: "抗纤维蛋白溶解药" },
        { id: "vitamin-k-hemostatic", name: "维生素K和其他止血药" }
      ]},
      { id: "antianemic", name: "抗贫血药", subcategories: [
        { id: "iron-preparations", name: "铁制剂" },
        { id: "vitamin-b12-folic-acid", name: "维生素B12和叶酸" }
      ]},
      { id: "blood-substitute", name: "血液代用品和灌注液", subcategories: [
        { id: "blood-products", name: "血液和相关制品" },
        { id: "electrolyte-solution", name: "影响电解质平衡的溶液" },
        { id: "parenteral-nutrition", name: "胃肠外营养液" },
        { id: "other-blood-substitute", name: "其他" }
      ]}
    ]
  },
  
  // 心血管系统药物
  cardiovascular: {
    name: "心血管系统药物",
    subcategories: [
      // 一、心脏疾病治疗药
      { id: "cardiac-disease-therapy", name: "心脏疾病治疗药", subcategories: [
        { id: "cardiotonic", name: "强心药" },
        { id: "other-cardiac-stimulant", name: "其他心脏兴奋药" },
        { id: "vasodilator", name: "血管扩张药" },
        { id: "other-cardiac-medications", name: "其他心脏疾病用药" }
      ]},
      // 二、抗心律失常药
      { id: "antiarrhythmic", name: "抗心律失常药" },
      // 三、抗高血压药
      { id: "antihypertensive", name: "抗高血压药", subcategories: [
        { id: "central-antiadrenergic", name: "中枢作用的抗肾上腺素能药" },
        { id: "peripheral-antiadrenergic", name: "外周作用的抗肾上腺素能药" },
        { id: "small-artery-smooth-muscle", name: "作用于小动脉平滑肌的药物" }
      ]},
      // 四、利尿剂
      { id: "diuretic", name: "利尿剂" },
      // 五、周围血管扩张药
      { id: "peripheral-vasodilator", name: "周围血管扩张药" },
      // 六、血管保护剂
      { id: "vascular-protector", name: "血管保护剂" },
      // 七、β受体拮抗剂
      { id: "vascular-protector", name: "β受体拮抗剂" , subcategories: [
        { id: "non-selective-receptor-antagonist", name: "非选择性受体拮抗剂" },
        { id: "selective-receptor-antagonist", name: "选择性受体拮抗剂" },
        { id: "alpha-beta-receptor-antagonist", name: "α和β受体拮抗剂" }
      ]},
      // 八、钙拮抗剂
      { id: "calcium-antagonist", name: "钙拮抗剂", subcategories: [
        { id: "vascular-selective-calcium-antagonist", name: "主要作用于血管的选择性钙拮抗剂" },
        { id: "cardiac-selective-calcium-antagonist", name: "直接作用于心脏的选择性钙拮抗剂" }
      ]},
      // 九、作用于肾素-血管紧张素系统的药物
      { id: "renin-angiotensin-system-agents", name: "作用于肾素-血管紧张素系统的药物" },
      // 十、血管紧张素I受体拮抗剂
      { id: "angiotensin-receptor-antagonist", name: "血管紧张素I受体拮抗剂" },
      // 十一、调节血脂药
      { id: "lipid-regulating-drugs", name: "调节血脂药", subcategories: [
        { id: "hmg-coa-reductase-inhibitor", name: "羟甲戊二酰辅酶A还原酶抑制剂" },
        { id: "fibrates", name: "贝特类" },
        { id: "other-lipid-regulating-drugs", name: "其他调节血脂药" }
      ]}
    ]
  },
  
  // 皮肤科药物
  dermatology: {
    name: "皮肤科药物",
    subcategories: [
      // 一、润肤剂和保护剂类
      { id: "emollient-protective", name: "润肤剂和保护剂类" },
      // 二、治疗伤口和溃疡药
      { id: "wound-ulcer-therapy", name: "治疗伤口和溃疡药" },
      // 三、治疗银屑病药
      { id: "psoriasis-therapy", name: "治疗银屑病药" },
      // 四、皮肤病用抗菌药和化疗药物
      { id: "antibacterial-chemotherapeutic", name: "皮肤病用抗菌药和化疗药物" },
      // 五、皮肤科用药
      { id: "dermatological-medications", name: "皮肤科用药" },
      // 六、抗菌剂和消毒剂
      { id: "antimicrobial-disinfectant", name: "抗菌剂和消毒剂" },
      // 七、抗痤疮制剂
      { id: "antiacne-preparations", name: "抗痤疮制剂" }
    ]
  },
  
  // 泌尿生殖系统药和性激素
  genitourinary: {
    name: "泌尿生殖系统药和性激素",
    subcategories: [
      { id: "gynecological-antimicrobial", name: "妇产抗感染药和抗菌药" },
      { id: "other-gynecological", name: "其他妇科用药" },
      { id: "sex-hormone", name: "性激素", subcategories: [
        { id: "androgen", name: "雄激素" },
        { id: "estrogen", name: "雌激素" },
        { id: "progestogen", name: "孕激素" }
      ]},
      { id: "urinary", name: "泌尿药" }
    ]
  },
  
  // 全身激素制剂（除性激素和胰岛素外）
  hormone: {
    name: "全身激素制剂（除性激素和胰岛素外）",
    subcategories: [
      {id: "corticotropin-pituitary-hypothalamic",name: "促皮质素，垂体和下丘脑激素及类似物"},
      {id: "corticosteroid-systemic",name: "全身用皮质激素类"},
      {id: "thyroid-therapy",name: "甲状腺治疗用药"},
      {id: "calcium-steroid",name: "钙内环境稳定素"}
    ]
  },
  
  // 抗感染药
  antiinfective: {
    name: "抗感染药",
    subcategories: [
      { id: "tetracyclines", name: "四环素类" },
      { id: "chloramphenicols", name: "氯霉素类" },
      { id: "penicillins", name: "节青霉素类", subcategories: [
        { id: "beta-lactamase-sensitive-penicillins", name: "对β-内酰胺酶敏感的青霉素" },
        { id: "broad-spectrum-penicillins", name: "广谱青霉素类" },
        { id: "beta-lactamase-resistant-penicillins", name: "对β-内酰胺酶耐受的青霉素" },
        { id: "beta-lactamase-inhibitors", name: "内酰胺酶抑制剂" }
      ]},
      { id: "cephalosporins", name: "头孢菌素类", subcategories: [
        { id: "first-generation-cephalosporins", name: "第一代头孢菌素" },
        { id: "second-generation-cephalosporins", name: "第二代头孢菌素" },
        { id: "third-generation-cephalosporins", name: "第三代头孢菌素" },
        { id: "fourth-generation-cephalosporins", name: "第四代头孢菌素" }
      ]},
      { id: "monobactams", name: "单酰胺类" },
      { id: "carbapenems-penems", name: "碳青霉烯类和青霉烯类" },
      { id: "sulfonamides", name: "磺胺类" },
      { id: "macrolides", name: "大环内酯类" },
      { id: "lincosamides", name: "林可胺类" },
      { id: "aminoglycosides", name: "氨基糖苷类抗菌药" },
      { id: "quinolones", name: "喹诺酮类抗菌药" },
      { id: "polymyxins", name: "多粘菌素类" },
      { id: "imidazole-derivatives", name: "咪唑衍生物" },
      { id: "nitrofurantoin-derivatives", name: "硝基呋喃衍生物" },
      { id: "other-antibacterials", name: "其他抗菌药" },
      { id: "antifungals", name: "抗真菌药" },
      { id: "antituberculosis", name: "治疗结核病药" },
      { id: "antileprosy", name: "治疗麻风病药" },
      { id: "antivirals", name: "抗病毒药" },
      { id: "antiaids", name: "抗艾滋病感染药" }
    ]
  },
  
  // 免疫血清与免疫球蛋白
  immuneserum: {
    name: "免疫血清与免疫球蛋白",
    subcategories: [
      { id: "immune-serum", name: "免疫血清" },
      { id: "immunoglobulin", name: "免疫球蛋白" },
      { id: "vaccine", name: "疫苗" }
    ]
  },
  
  // 抗肿瘤药及免疫调节药
  antineoplastic: {
    name: "抗肿瘤药及免疫调节药",
    subcategories: [
      { id: "alkylating-agents", name: "烷化剂" },
      { id: "antimetabolites", name: "抗代谢药" },
      { id: "plant-alkaloids", name: "植物生物碱及其他天然药物" },
      { id: "cytotoxic-antibiotics", name: "细胞毒类抗生素及相关药物" },
      { id: "other-antineoplastic", name: "其他抗肿瘤药" },
      { id: "hormones-antagonists", name: "激素类及激素拮抗剂" },
      { id: "immunostimulants", name: "免疫兴奋剂" },
      { id: "immunosuppressants", name: "免疫抑制剂" }
    ]
  },
  
  // 肌肉骨骼系统药物
  musculoskeletal: {
    name: "肌肉骨骼系统药物",
    subcategories: [
      { id: "antiinflammatory-antirheumatic", name: "抗盐和抗风湿药" },
      { id: "joint-muscle-topical", name: "关节和肌肉痛局部用药" },
      { id: "antigout", name: "抗痛风药" },
      { id: "bone-therapy", name: "治疗骨病药" },
      { id: "other-musculoskeletal", name: "其他肌肉骨骼系统疾病用药" }
    ]
  },
  
  // 抗寄生虫药物
  antiparasitic: {
    name: "抗寄生虫药物",
    subcategories: [
      { id: "antiparasitic", name: "抗寄生虫药物" }
    ]
  },
  
  // 呼吸系统药物
  respiratory: {
    name: "呼吸系统药物",
    subcategories: [
      { id: "nasal-medication", name: "鼻部制剂" },
      { id: "obstructive-airway", name: "用于阻塞性气道疾病的药物", 
        subcategories: [
          { id: "inhaled-adrenergics", name: "吸入用肾上腺素能类药" },
          { id: "other-inhaled-obstructive", name: "治疗阻塞性气道疾病的其他吸入药物" },
          { id: "systemic-adrenergics", name: "全身用肾上腺素类药" },
          { id: "other-systemic-adrenergics", name: "其他全身用药物" }
        ]
      },
      { id: "cough-cold", name: "咳嗽和感冒制剂" },
      { id: "antihistamine-systemic", name: "全身用抗组胺药" },
      { id: "other-respiratory", name: "其他呼吸系统药物" }
    ]
  },
  
  // 眼科用药
  ophthalmic: {
    name: "眼科用药",
    subcategories: [
      { id: "ophthalmic-antiinfective", name: "抗感染药" },
      { id: "ophthalmic-antiinflammatory", name: "抗炎药" },
      { id: "ophthalmic-glaucoma-miotics", name: "抗青光眼制剂和缩瞳剂" },
      { id: "ophthalmic-mydriatics-cycloplegics", name: "散瞳药及睫状肌麻醉药" }
    ]
  },
  
  // 耳科用药
  otologic: {
    name: "耳科用药",
    subcategories: [
      { id: "otologic", name: "耳科用药" }
    ]
  },
  
  // 解毒药和营养药
  antidote: {
    name: "解毒药和营养药",
    subcategories: [
      { id: "antidote", name: "解毒药" },
      { id: "nutrition", name: "营养药" }
    ]
  }
};
type DrugCategoryKey = keyof typeof drugCategories;

const categoryId = computed(() => {
  // 如果没有路由参数，默认显示血液系统药物
  return (route.params.id as DrugCategoryKey) || 'blood';
});
const categoryName = computed(() => drugCategories[categoryId.value]?.name || "药品分类");
const subcategoriesData = computed(() => drugCategories[categoryId.value]?.subcategories || []);

// 子类别详情映射
const subCategoryDetails: Record<string, { description: string; icon: any; color: string; drugCount?: number }> = {
  'oral-disease': { description: '用于治疗各类口腔疾病的药物', icon: medical, color: '#667eea' },
  'gastric-acid': { description: '抑制胃酸分泌的药物', icon: medical, color: '#667eea' },
  'functional-gi': { description: '调节胃肠道功能的药物', icon: medical, color: '#667eea' },
  'antiemetic': { description: '预防并治疗恶心呕吐的药物', icon: medical, color: '#667eea' },
  'liver-gallbladder': { description: '肝胆疾病治疗药物', icon: medical, color: '#667eea' },
  'constipation': { description: '缓解便秘症状的药物', icon: medical, color: '#667eea' },
  'antidiarrheal': { description: '治疗腹泻的药物', icon: medical, color: '#667eea' },
  'digestive-enzyme': { description: '消化酶类药物', icon: medical, color: '#667eea' },
  'other-digestive': { description: '其他消化系统药物', icon: medical, color: '#667eea' },
  'insulin': { description: '胰岛素类药物', icon: medical, color: '#667eea' },
  'oral-hypoglycemic': { description: '口服降糖药', icon: medical, color: '#667eea' },
  'glucagon-like': { description: '胰高血糖素样肽-1受体激动剂', icon: medical, color: '#667eea' },
  'dpp4-inhibitor': { description: '二肽基肽酶-4抑制剂', icon: medical, color: '#667eea' },
  'sglt2-inhibitor': { description: '钠-葡萄糖协同转运蛋白2抑制剂', icon: medical, color: '#667eea' },
  'other-diabetes': { description: '其他糖尿病药物', icon: medical, color: '#667eea' },
  'antithrombotic': { description: '抗血栓形成药物', icon: medical, color: '#667eea' },
  'antihemorrhagic': { description: '抗出血药物', icon: medical, color: '#667eea' },
  'antianemic': { description: '抗贫血药物', icon: medical, color: '#667eea' },
  'cardiac-therapy': { description: '心脏病治疗药物', icon: medical, color: '#667eea' },
  'antihypertensive': { description: '抗高血压药物', icon: medical, color: '#667eea' },
  'diuretic': { description: '利尿药物', icon: medical, color: '#667eea' }
};

// 为子类别添加描述、图标和药物数量
const subcategories = computed<Subcategory[]>(() => {
  return subcategoriesData.value.map(sub => ({
    ...sub,
    description: subCategoryDetails[sub.id]?.description || `该子类别包含多种${sub.name}。`,
    icon: subCategoryDetails[sub.id]?.icon || medical,
    drugCount: subCategoryDetails[sub.id]?.drugCount || Math.floor(Math.random() * 20) + 5
  }));
});

// 计算过滤后的子类别列表
const filteredSubcategories = computed(() => {
  if (!searchQuery.value.trim()) {
    return subcategories.value;
  }
  
  const query = searchQuery.value.toLowerCase();
  return subcategories.value.filter(subcategory => 
    subcategory.name.toLowerCase().includes(query) ||
    (subcategory.description && subcategory.description.toLowerCase().includes(query))
  );
});

// 递归计算药物数量
const calculateTotalDrugs = (subs: Subcategory[]): number => {
  return subs.reduce((sum: number, sub: Subcategory): number => {
    const count = sub.drugCount || 0;
    const nestedCount = sub.subcategories ? calculateTotalDrugs(sub.subcategories) : 0;
    return sum + count + nestedCount;
  }, 0);
};

// 计算总药物数量
const totalDrugs = computed(() => {
  return calculateTotalDrugs(subcategories.value);
});

const onSubcategoryClick = (subcategory: Subcategory) => {
  // 如果有子类别，则导航到第一个子类别
  if (subcategory.subcategories && subcategory.subcategories.length > 0) {
    const firstSubSubcategory = subcategory.subcategories[0];
    router.push(`/drug-list/${firstSubSubcategory.id}`);
  } else {
    // 如果没有子类别，则导航到该子类别的药品列表
    router.push(`/drug-list/${subcategory.id}`);
  }
};

// 切换下拉框展开/收起状态
const toggleDropdown = (categoryId: string) => {
  expandedDropdowns.value[categoryId] = !expandedDropdowns.value[categoryId];
};

// 处理子类别点击事件
const onSubSubcategoryClick = (subSubcategory: Subcategory) => {
  router.push(`/drug-list/${subSubcategory.id}`);
};



onMounted(() => {
  if (!drugCategories[categoryId.value]) {
    router.back();
    return;
  }
  
  const details = categoryDetails[categoryId.value] || { 
    description: '该类药物的详细信息正在完善中', 
    icon: medical, 
    color: '#667eea' 
  };
  
  categoryDescription.value = details.description;
  categoryIcon.value = details.icon;
  categoryColor.value = details.color;
  categoryImage.value = details.image || null;
});
</script>

<style scoped>
.custom-header {
  --background: linear-gradient(135deg, #2979FF 0%, #DBEAFF 100%);
  --color: white;
}

.app-title {
  font-weight: 600;
  font-size: 1.2rem;
  color: #000000;
}

.custom-content {
  --background: linear-gradient(180deg, #F0F7FF 0%, #FFFFFF 100%);
  --padding-bottom: calc(20px + env(safe-area-inset-bottom) + 40px); /* 使用Ionic的padding-bottom变量 */
  min-height: 100vh;
  overflow: visible; 
  padding-bottom: calc(20px + env(safe-area-inset-bottom) + 40px); /* 增加底部内边距，考虑安全区域和底部导航栏 */
}

.container {
  padding: 16px;
  position: relative;
}

.container::before {
  content: "";
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  height: 200px;
  background: linear-gradient(180deg, #F0F7FF 0%, transparent 100%);
  pointer-events: none;
  z-index: 0;
}

.container > * {
  position: relative;
  z-index: 1;
}

/* 类别详情卡片样式 */
.category-info-card {
  margin-bottom: 24px;
  border-radius: 16px;
  overflow: hidden;
  box-shadow: 0 4px 15px rgba(0, 0, 0, 0.05);
}

.category-info-content {
  display: flex;
  flex-direction: column;
  gap: 16px;
  padding: 20px;
}
/* PNG图片背景圆圈的大小 */
.category-icon-large {
  display: flex;
  justify-content: center;
  align-items: center;
  width: 100px;
  height: 100px;
  border-radius: 50%;
  background: linear-gradient(135deg, rgba(102, 126, 234, 0.1), rgba(118, 75, 162, 0.1));
  margin: 0 auto;
}
/* PNG图片的大小 */
.custom-category-image {
  width: 64px;
  height: 64px;
  object-fit: contain;
}

.category-icon-large ion-icon {
  font-size: 40px;
}

.category-details {
  text-align: center;
}
/*合理用药描述子类别的名字*/
.category-title-large {
  font-size: 38px;
  font-weight: 700;
  color: #333;
  margin-bottom: 8px;
}
/*合理用药描述子类别的文字*/
.category-description {
  font-size: 18px;
  color: #666;
  line-height: 1.5;
  margin-bottom: 16px;
}

.category-stats {
  display: flex;
  justify-content: center;
  gap: 32px;
  margin-top: 12px;
}

.stat-item {
  text-align: center;
}
/*合理用药子类别的两个数字*/ 
.stat-number {
  display: block;
  font-size: 38px;
  font-weight: 700;
  color: #007AFF;
}
/*合理用药子类别数字下面的文字*/ 
.stat-label {
  display: block;
  font-size: 20px;
  color: #999;
  margin-top: 4px;
}

/* 搜索栏样式 */
.search-container {
  margin-bottom: 16px;
}

.custom-searchbar {
  --background: white;
  --color: #333;
  --placeholder-color: #999;
  --border-radius: 12px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.05);
  border: 1px solid rgba(0, 0, 0, 0.05);
}

.subcategories-section {
  margin: 0 auto;
  padding: 0 16px;
  max-width: 1200px;
  overflow: visible;
}

.subcategory-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.subcategory-wrapper {
  overflow: visible;
  margin-bottom: 12px;
  transition: all 0.25s ease;
}

.subcategory-item {
  --min-height: 64px;
  --background: #ffffff;
  --color: #2d3748;
  --border-color: #e0e0e0;
  height: 56px;
  background: #ffffff;
  border-radius: 12px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  transition: all 0.25s ease;
  position: relative;
  border: 1px solid #e0e0e0;
  z-index: 10;
}

.subcategory-item:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}



.subcategory-icon {
  font-size: 30px;
  color: #007AFF;
}
/* 子类别标签样式 */
.subcategory-label {
  font-size: 20px;
  font-weight: 500; 
  color: #2d3748;
}

.atomic-subcategory-label {
  font-size: 15px;
  font-weight: 400;
  color: #4a5568;
}

.arrow-icon {
  color: #a0aec0;
  font-size: 20px;
  transition: transform 0.3s ease;
}

.subcategory-item:hover .arrow-icon {
  color: #667eea;
}

/* 响应式设计 */
@media (min-width: 768px) {
  .subcategory-list {
    display: grid;
    grid-template-columns: repeat(2, 1fr);
    gap: 12px;
  }
  
  .nested-subcategory-item {
    --min-height: 56px;
    margin-left: 0;
  }
  
  .dropdown-menu {
    margin: -8px 0 8px 16px;
  }
}

.subcategory-item:hover .subcategory-label {
  color: #2979FF !important;
}

.subcategory-item:hover .subcategory-icon {
  color: #2979FF !important;
  transform: scale(1.1);
}

.subcategory-item:hover .arrow-icon {
  color: #2979FF !important;
  opacity: 1;
  transform: translateX(2px);
}

.subcategory-item:hover {
  --color: #2979FF !important;
}

/* 响应式设计 */
@media (max-width: 375px) {
  .container {
    padding: 12px;
  }
  
  .subcategory-item {
    padding: 12px;
  }
  
  .subcategory-label {
    font-size: 1rem;
  }
}

@media (min-width: 768px) {
  .container {
    max-width: 720px;
    margin: 0 auto;
  }
  
  .subcategory-list {
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 12px;
  }
  
  .subcategory-item {
    margin-bottom: 0;
  }
}

@media (min-width: 1024px) {
  .container {
    max-width: 960px;
  }
  
  .subcategory-list {
    grid-template-columns: 1fr 1fr 1fr;
  }
}

/* 下拉框样式 */
.dropdown-container {
  margin-bottom: 12px;
  transition: all 0.3s ease;
}

.dropdown-trigger {
  --min-height: 64px;
  --background: #ffffff;
  --color: #2d3748;
  --border-color: #e0e0e0;
  height: 56px;
  background: #ffffff;
  border-radius: 12px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  transition: all 0.25s ease;
  position: relative;
  border: 1px solid #e0e0e0;
  z-index: 10;
}

.dropdown-trigger:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}

.dropdown-content {
  margin-top: 8px;
  border-radius: 12px;
  overflow: hidden;
  box-shadow: 0 4px 15px rgba(0, 0, 0, 0.08);
  background: #ffffff;
  border: 1px solid #e0e0e0;
  animation: dropdownSlide 0.3s ease-out;
}

.sub-subcategory-item {
  --min-height: 50px;
  --background: #f8f9fa;
  --color: #4a5568;
  height: 50px;
  background: #f8f9fa;
  border-bottom: 1px solid #e2e8f0;
  transition: all 0.2s ease;
  padding-left: 16px;
}

.sub-subcategory-item:last-child {
  border-bottom: none;
}

.sub-subcategory-item:hover {
  --background: #edf2f7;
  background: #edf2f7;
}

.sub-subcategory-icon {
  font-size: 24px;
  color: #4299e1;
  margin-left: 8px;
}

.sub-subcategory-label {
  font-size: 16px;
  font-weight: 500;
  color: #4a5568;
}

/* 下拉框动画 */
@keyframes dropdownSlide {
  from {
    opacity: 0;
    transform: translateY(-10px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

/* 响应式设计 */
@media (max-width: 768px) {
  .dropdown-content {
    margin-top: 4px;
  }
  
  .sub-subcategory-item {
    height: 48px;
    --min-height: 48px;
  }
  
  .sub-subcategory-label {
    font-size: 15px;
  }
  
  .sub-subcategory-icon {
    font-size: 20px;
  }
}
</style>