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
    
    <ion-content class="custom-content">
      <div class="container">
        <!-- 子类别信息卡片 -->
        <ion-card class="subcategory-info-card">
          <ion-card-content class="subcategory-info-content">
            <div class="subcategory-details">
              <h2 class="subcategory-title-large">{{ categoryName }}</h2>
              <p class="subcategory-description">{{ subcategoryDescription }}</p>
              <div class="subcategory-meta">
                <span class="drug-count">{{ drugs.length }} 种药物</span>
              </div>
            </div>
          </ion-card-content>
        </ion-card>
        
        <!-- 搜索和排序 -->
        <div class="search-sort-container">
          <div class="search-container">
            <ion-searchbar
              v-model="searchQuery"
              placeholder="搜索药品"
              animated
              show-cancel-button="never"
              class="custom-searchbar"
            ></ion-searchbar>
          </div>
          <div class="sort-options">
            <ion-segment v-model="sortBy" class="custom-segment">
              <ion-segment-button value="name" class="segment-button">
                <ion-label>名称</ion-label>
              </ion-segment-button>
              <ion-segment-button value="common" class="segment-button">
                <ion-label>常用</ion-label>
              </ion-segment-button>
            </ion-segment>
          </div>
        </div>

        <!-- 空状态提示 -->
        <div v-if="sortedFilteredDrugs.length === 0" class="empty-state">
          <ion-icon name="medical-outline" class="empty-icon"></ion-icon>
          <p class="empty-text">暂无相关药品信息</p>
        </div>

        <!-- 药品列表 -->
        <ion-list class="drug-list" v-else>
          <ion-item 
            v-for="drug in sortedFilteredDrugs" 
            :key="drug.id" 
            class="drug-item"
            @click="navigateToDetail(drug.id)"
          >
            <div class="drug-item-left">
              <div class="drug-icon-small">
                <img :src="getDrugIconPath(drug.icon)" :alt="drug.name + '图标'" @error="handleImageError" class="drug-icon-img">
              </div>
              <div class="drug-item-info">
                <div class="drug-name-row">
                  <h3 class="drug-item-name">{{ drug.name }}</h3>
                  <span v-if="drug.isCommon" class="common-badge">常用</span>
                </div>
                <p class="drug-item-category">{{ drug.genericName }}</p>
                <p class="drug-item-brief">{{ drug.brief }}</p>
                <div v-if="drug.warnings && drug.warnings.length > 0" class="warning-badge">
                  <ion-icon name="alert-circle" class="warning-icon"></ion-icon>
                  <span>用药需谨慎</span>
                </div>
              </div>
            </div>
            <ion-icon name="chevron-forward" class="forward-icon"></ion-icon>
          </ion-item>
        </ion-list>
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
  IonItem, 
  IonIcon, 
  IonBackButton,
  IonButtons,
  IonList,
  IonSearchbar,
  IonCard,
  IonCardContent,
  IonSegment,
  IonSegmentButton,
  IonLabel
} from '@ionic/vue';
import { ref, computed, onMounted } from 'vue';
import { useRouter, useRoute } from 'vue-router';
// 图标作为字符串在模板中使用，不需要导入ionicons图标组件

interface Drug {
  id: string;
  name: string;
  genericName: string;
  icon: string;
  brief: string;
  categoryId: string;
  isCommon: boolean;
  warnings: string[];
}

const router = useRouter();
const route = useRoute();
const searchQuery = ref('');
const drugs = ref<Drug[]>([]);
const categoryName = ref('');
const sortBy = ref('name');
const subcategoryDescription = ref('');
const parentCategoryName = ref('');

// 子类别描述映射
const categoryDescriptions: Record<string, string> = {
  'anti-peptic-ulcer': '包含：抗酸药、H2受体阻断药、质子泵抑制药、胃黏膜保护药、前列腺素类、其他',
  'digestive-aid': '一类能够补充消化酶、促进消化液分泌或调节胃肠功能，从而帮助机体消化食物、缓解消化不良症状的药物。',
  'gastrointestinal-antispasmodic': '一类能够松弛胃肠道平滑肌、减弱胃肠蠕动和缓解痉挛性疼痛的药物。',
  'prokinetic-antiemetic': '促肠胃动力药可增强胃肠蠕动，促进胃排空与肠道传输，适用于消化不良、胃食管反流、胃轻瘫等；止吐药通过抑制呕吐中枢或阻断神经信号缓解恶心呕吐，常用于化疗、术后、晕动病等场景；催吐药通过刺激胃黏膜诱发呕吐，仅用于误食毒物等紧急情况，但需严格评估风险。三者均需遵医嘱使用，避免自行滥用。',
  'antidiarrheal-laxative': '止泻药通过减少肠道蠕动或吸附毒素、水分来缓解腹泻，适用于急性肠炎、感染性腹泻等，需注意补充水分防止脱水；泻药通过促进肠道蠕动、软化粪便或增加水分来帮助排便，适用于便秘、肠道准备等，长期滥用可能导致依赖或电解质紊乱。',
  'intestinal-microecology': '肠道微生态药是通过调节肠道菌群平衡来改善肠道功能的药物，主要作用包括补充有益菌、促进菌群平衡或抑制有害菌生长。适用于腹泻、便秘、肠易激综合征、炎症性肠病等肠道功能紊乱，以及抗生素相关菌群失调的辅助治疗。',
  'hepatobiliary-disease': '包含：治肝性脑疾病药、治疗肝炎辅助药、利胆药',
  'hepaticencephalopathy': '是指能够降低血氨水平、纠正氨基酸代谢失衡或调节神经递质，从而改善因严重肝功能障碍或门体分流引起的中枢神经系统功能失调（即肝性脑病）的药物。',
  'hepatitis-adjuvant': '是指能够改善肝脏功能、促进肝细胞再生、增强肝脏解毒能力、减轻肝脏炎症或促进胆汁排泄的一类药物。',
  'choleretic': '能够促进胆汁分泌或促进胆囊排空（收缩）的一类药物。',
  'pancreatitis-therapy': '治疗胰腺炎药主要通过抑制胰腺外分泌、控制炎症反应、缓解腹痛及支持器官功能来改善病情。例如抑制胃酸/胰液分泌以减少胰腺刺激，抗感染治疗预防或治疗胰腺坏死，镇痛药物缓解剧烈腹痛，同时配合营养支持（如肠内/肠外营养）维持代谢平衡。',
  'antacid': '是用于中和胃酸、降低胃内酸度，迅速缓解胃灼热、疼痛等症状的弱碱性无机化合物，通过直接中和胃酸而非抑制胃酸分泌来发挥作用，适用于胃酸过多引起的多种消化系统疾病。',
  'h2-receptor-antagonist': '一类通过竞争性阻断胃壁细胞基底膜上的H2受体，抑制组胺与受体结合，从而减少胃酸分泌的药物。这类药物主要作用于胃酸分泌的中间环节，对基础胃酸分泌的抑制作用最强，尤其适用于夜间胃酸分泌的控制，但对其他途径（如胃泌素、乙酰胆碱）刺激引起的胃酸分泌抑制作用相对较弱。',
  'proton-pump-inhibitor': '一类通过不可逆地抑制胃壁细胞顶端膜上的H+-K+-ATP酶（质子泵），阻断胃酸分泌的最后步骤，从而强效抑制胃酸分泌的药物。这类药物作用于胃酸分泌的终末环节，能够抑制各种刺激（包括组胺、胃泌素、乙酰胆碱等）引起的胃酸分泌，是目前抑酸作用最强、最持久的药物。',
  'gastric-mucosa-protective': '一类通过增加胃黏膜血流、促进黏液和碳酸氢盐分泌、增强胃黏膜屏障功能，或在胃黏膜表面形成保护膜，从而预防和治疗胃黏膜损伤并促进组织修复的药物。这类药物不直接抑制胃酸分泌，而是通过增强胃黏膜自身防御机制，防止胃酸、胃蛋白酶等对胃黏膜的进一步损伤。',
  'prostaglandin': '该类药物能够作用于胃壁细胞，抑制基础及刺激后的胃酸分泌，其抑酸作用的强度与药物剂量呈正比。它们能够通过增加胃黏膜血流量、促进胃黏液和碳酸氢盐的合成与分泌，从而增强胃黏膜屏障功能，防止胃酸、胃蛋白酶及有害物质对胃黏膜造成损伤或坏死，起到保护胃黏膜的作用。',
  'other-ulcer': '其他抗消化性溃疡病药物',
  'other-digestive': '其他消化系统相关药物',
  'oral-preparation': '是直接作用于口腔黏膜、牙齿或咽喉的药物制剂，核心特点为局部快速起效、减少全身吸收风险。',
  'insulin': '是外源性补充或模拟人体胰岛素的降糖药物，核心作用是通过促进葡萄糖摄取利用、抑制肝糖输出来降低血糖，是1型糖尿病患者的必需治疗，也是2型糖尿病患者在口服药失效或存在禁忌时的关键选择。',
  'short-acting-insulin': '一类通过皮下注射给药，能够迅速降低血糖，主要用于控制餐后血糖高峰的胰岛素制剂。',
  'intermediate-acting-insulin': '一类通过改变胰岛素的酸碱度或加入特定成分（如鱼精蛋白和锌离子），使其在体内吸收缓慢、作用时间延长的胰岛素制剂。',
  'premixed-insulin': '短效胰岛素与中效胰岛素按一定比例预先混合制成的双时相胰岛素制剂。',
  'biguanides': '一类通过抑制肝糖原异生、减少肝脏葡萄糖输出以及增加外周组织对葡萄糖的摄取和利用来降低血糖的口服降糖药物。',
  'sulfonylureas': '磺酰脲类衍生物特指一类口服降血糖药。它们通过刺激胰腺胰岛β细胞释放胰岛素来降低血糖，主要用于治疗2型糖尿病。',
  'alpha-glucosidase-inhibitors': '一类通过竞争性抑制小肠黏膜刷状缘的α-葡萄糖苷酶，从而延缓碳水化合物在肠道内的消化和吸收，以降低餐后高血糖的口服降糖药物。',
  'thiazolidinediones': '一类胰岛素增敏剂，它们并非刺激胰岛素分泌，而是通过增强机体对自身胰岛素的敏感性来降低血糖。',
  'dpp4-inhibitors': '一类口服降糖药，通过抑制DPP-4酶，保护体内天然的"肠促胰素"，从而智能、平稳地降低血糖。',
  'oral-hypoglycemic': '是通过口服途径降低血糖的药物，主要用于2型糖尿病患者的血糖控制。',
  'antithrombotic': '抗血栓形成药通过抑制血小板聚集、抗凝或溶解血栓等机制，预防或治疗动脉/静脉血栓形成，是心脑血管疾病（如心梗、脑梗）、深静脉血栓等的关键防治药物。',
  'antihemorrhagic': '抗出血药通过促进凝血、收缩血管或抑制纤溶等机制实现止血功能，主要用于手术、创伤、出血性疾病（如血友病）或消化道/泌尿系统出血等场景。',
  'antianemic': '抗贫血药是用于纠正贫血状态、恢复血红蛋白及红细胞正常水平的药物，核心机制包括补充造血必需物质（如铁、叶酸、维生素B₁₂）、刺激骨髓造血功能或调节免疫异常。适用于各类贫血（如缺铁性、营养性、慢性病性等），需先明确贫血病因后针对性使用。',
  'cardiac-disease-therapy': '用于治疗各种心脏疾病的药物。',
  'cardiotonic': '强心药（正性肌力药）是选择性增强心肌收缩力的药物，主要用于治疗充血性心力衰竭（CHF）。',
  'other-cardiac-stimulant': '其他具有心脏兴奋作用的药物。',
  'vasodilator': '该类药物是一类通过直接或间接作用舒张血管平滑肌、降低血管阻力、改善血液循环的药物。',
  'other-cardiac-medications': '其他用于治疗心脏疾病的药物。',
  'antiarrhythmic': '该类药物是用于治疗心律失常的专用药物，通过调节心脏电生理活动，恢复或维持正常心跳节律及速率。',
  'antihypertensive': '用于降低血压，治疗高血压的药物。',
  'central-antiadrenergic': '该类药物是一类通过阻断或调节中枢神经系统（尤其是脑干、脊髓）肾上腺素能受体活性，抑制交感神经兴奋性，从而产生镇静、降压、抗焦虑或抗戒断等临床效应的药物。',
  'peripheral-antiadrenergic': '该类药物是一类通过阻断外周肾上腺素受体（α、β受体），拮抗肾上腺素、去甲肾上腺素或拟肾上腺素药的外周效应，从而产生血管扩张、血压下降、心率减慢等作用的药物。',
  'small-artery-smooth-muscle': '该类药物通过直接或间接调节小动脉平滑肌细胞的收缩与舒张功能，改变血管张力及血流动力学，从而影响血压、血流分布及器官灌注。',
  'diuretic': '该类药物通过调节肾脏对电解质（如钠、氯、钾）及水分的重吸收与排泄功能，增加尿液生成量及排出速率，从而减少体内循环血量、降低血管内容量负荷、调节渗透压及电解质平衡。其核心作用机制聚焦于影响肾小管及集合管的离子转运过程，最终实现体液潴留减少、血压调控或水肿缓解的生理效应。',
  'peripheral-vasodilator': '一类通过直接或间接舒张外周血管（如小动脉、静脉）平滑肌，降低外周血管阻力，调节局部或全身血流动力学，从而改善组织器官灌注、减轻心脏前后负荷或缓解血管痉挛状态的药物。其核心作用机制聚焦于对周围血管平滑肌收缩-舒张功能的调控，最终实现血压调节、循环容量优化或血管痉挛缓解的生理效应。',
  'vascular-protector': '保护血管内皮细胞，改善血管功能的药物。',
  'non-selective-receptor-antagonist': '一类通过高度特异性结合并阻断心血管系统中特定受体（如α、β肾上腺素受体、血管紧张素Ⅱ受体等），拮抗内源性配体或激动剂的生物效应，从而精准调控血压、心率、血管张力或心肌收缩力等生理功能，最终实现心血管疾病治疗目标的药物。',
  'alpha-beta-receptor-antagonist': '一类通过同时阻断心血管系统中α肾上腺素受体（如α₁、α₂）和β肾上腺素受体（如β₁、β₂）的生物活性，拮抗内源性儿茶酚胺（如去甲肾上腺素、肾上腺素）或外源性激动剂的作用，从而协同调控血管张力、心率、心肌收缩力及外周阻力，最终实现血压调节、心肌耗氧量减少或血管痉挛缓解等心血管保护效应的药物。其核心特征在于对α、β受体的双重选择性阻断作用。',
  'calcium-antagonist': '阻断钙通道，扩张血管，降低血压的药物。',
  'vascular-selective-calcium-antagonist': '一类通过高度特异性阻断血管平滑肌细胞膜上的钙离子通道（如L型电压依赖性钙通道），抑制细胞外钙离子内流，从而选择性诱导血管平滑肌舒张、降低外周血管阻力、调节局部或全身血流动力学，最终实现血压调控、血管痉挛缓解或器官灌注改善的药物。',
  'cardiac-selective-calcium-antagonist': '一类通过高度特异性阻断心脏心肌细胞膜上的钙离子通道（如L型电压依赖性钙通道），抑制细胞外钙离子内流，从而直接调节心肌收缩力、心率、房室传导及心脏电生理活动，最终实现心肌耗氧量减少、心绞痛缓解或心律失常控制的药物。',
  // 九、作用于肾素-血管紧张素系统的药物
  'renin-angiotensin-system-agents': '作用于肾素-血管紧张素系统的药物（如ACEI、ARB、DRI等）主要通过抑制血管紧张素Ⅱ生成或阻断其作用，降低血压、减少水钠潴留，改善心肌重构和血管功能，保护肾脏，减少心血管疾病风险，是高血压、心衰、肾病等治疗的核心药物。',
  // 十、血管紧张素I受体拮抗剂
  'angiotensin-receptor-antagonist': '通过阻断血管紧张素II与AT1受体结合，抑制血管收缩、醛固酮释放，降低血压；同时减少蛋白尿、延缓肾损伤，保护心肾，是高血压、慢性肾病及心衰治疗的重要药物。',
  'lipid-regulating-drugs': '用于调节血脂水平的药物。',
  'hmg-coa-reductase-inhibitor': '一类通过特异性抑制肝脏中羟甲戊二酰辅酶A（HMG-CoA）还原酶活性，阻断内源性胆固醇生物合成限速步骤，从而降低血浆总胆固醇、低密度脂蛋白胆固醇（LDL-C）水平，并调节脂蛋白代谢的药物。',
  'fibrates': '一类通过特异性激活过氧化物酶体增殖物激活受体α（PPAR-α），增强脂蛋白脂酶活性，促进极低密度脂蛋白（VLDL）分解代谢及甘油三酯清除，同时抑制肝脏合成甘油三酯并调节脂蛋白转运，最终实现血浆甘油三酯水平显著降低、低密度脂蛋白胆固醇（LDL-C）适度降低及高密度脂蛋白胆固醇（HDL-C）升高的脂质代谢调控药物。',
  'other-lipid-regulating-drugs': '其他用于调节血脂的药物',
  // 皮肤科药物新分类描述
  'emollient-protective': '润滑剂通常是指那些富含油脂的物质。它们的主要作用是填充在干燥、粗糙的皮肤角质细胞间隙中，通过增加皮肤的水合作用（即锁住水分），使皮肤变得柔软、平滑，并减少干燥和脱屑。',
  'emollient': '一类富含油脂成分的润肤药物，通过填充干燥、粗糙皮肤角质细胞间隙，增加皮肤水合作用，有效锁住水分，使皮肤恢复柔软、平滑状态，显著减少干燥和脱屑现象。',
  'wound-ulcer-therapy': '一类通过促进创面修复、抑制病原微生物增殖、调节局部炎症反应或改善微循环等机制，直接作用于皮肤或黏膜损伤部位，加速创伤愈合、控制溃疡进展、减少瘢痕形成或预防继发感染的药物。',
  'wound-ulcer': '一类专门用于治疗各种创伤和溃疡的外用药物，通过促进创面修复、抑制病原微生物增殖、调节局部炎症反应或改善微循环等机制，直接作用于皮肤或黏膜损伤部位，加速创伤愈合、控制溃疡进展、减少瘢痕形成或预防继发感染。',
  'psoriasis-therapy': '一类通过调节免疫异常、抑制角质形成细胞过度增殖或改善皮肤炎症反应等核心机制，直接作用于银屑病病理环节（如红斑、鳞屑、皮损形成或关节损害），实现疾病症状控制、复发减少及生活质量提升的皮肤科专用药物。',
  'antipsoriatic': '一类通过调节免疫异常、抑制角质形成细胞过度增殖或改善皮肤炎症反应等核心机制，直接作用于银屑病病理环节（如红斑、鳞屑、皮损形成或关节损害），实现疾病症状控制、复发减少及生活质量提升的皮肤科专用药物。',
  'antibacterial-chemotherapeutic': '皮肤病用抗菌药‌主要针对细菌感染性皮肤病（如毛囊炎、脓疱疮）；化疗药物‌通常指用于治疗皮肤恶性肿瘤（如皮肤癌）的抗肿瘤药',
  'antifungal-dermatology': '指用于治疗由细菌、真菌、支原体等病原微生物引起的皮肤感染性疾病的药物。在皮肤科领域特指用于治疗皮肤恶性肿瘤（如基底细胞癌、皮肤T细胞淋巴瘤）或某些免疫介导的炎症性皮肤病（如严重银屑病、天疱疮）的化学治疗药物。',
  'vitamins': '维生素是人体无法自行合成或合成量不足的微量营养素，需通过饮食或补充剂获取。它们参与能量代谢、免疫调节、细胞修复等关键生理过程，对维持视力、凝血、神经功能等至关重要。',
  'minerals': '是用于补充人体必需矿物质（如钙、铁、锌等）的膳食补充产品，主要针对饮食摄入不足或特定生理需求（如孕期、老年人）。',
  'blood-substitute': '血液代用品是指具有载氧功能、维持血液渗透压和酸碱平衡及扩充血容量的人工制剂。灌注液是指通过灌注方式将药物或液体直接送达特定病变部位或需要治疗区域的液体药物。这类产品在手术和治疗过程中发挥着重要作用。',
  'blood-products': '血液和相关制品是指来源于人体血液或通过生物技术制备的血液成分制品，包括全血、红细胞悬液、血小板、血浆、白蛋白、免疫球蛋白等。这些制品主要用于补充血液成分、维持血容量、改善凝血功能或提供被动免疫。',
  'electrolyte-solution': '影响电解质平衡的溶液是指能够调节机体水电解质平衡、维持正常体液容量和渗透压、纠正电解质紊乱的溶液制剂。这类药物通过影响肾脏的排泄功能、调节体液中电解质浓度等方式发挥作用，包括各种电解质平衡液、透析液等。','parenteral-nutrition': '胃肠外营养液是指通过静脉途径为患者提供全面营养支持的液体制剂，主要用于无法经胃肠道摄取足够营养的患者，包括高渗葡萄糖溶液、氨基酸溶液、脂肪乳剂等。',
  'other-blood-substitute': '其他血液代用品和灌注液是指不属于上述分类的血液替代产品和灌注液，包括人工血浆扩容剂、血液保存液、器官保存液等特殊用途的液体制剂。',
  'electrolyte-affecting': '影响电解质平衡的药物是指能够调节机体水电解质平衡、维持正常体液容量和渗透压、纠正电解质紊乱的药物。这类药物通过影响肾脏的排泄功能、调节体液中电解质浓度等方式发挥作用。',
  'other-hematology': '其他血液和造血系统相关药物。',
  'antibiotic-dermatology': '用于治疗皮肤病的抗生素药物',
  'corticosteroid-dermatology': '用于治疗皮肤病的皮质甾体激素类药物',
  'dermatological-medications': '用于治疗各种皮肤疾病的药物',
  'antipruritic': '皮肤科用药指依据《中国药典》四部通用技术要求，专用于皮肤疾病诊断、治疗或预防的药物制剂总称。',
  'other-dermatology': '其他用于治疗皮肤疾病的药物',
  'antimicrobial-disinfectant': '抗菌剂是通过抑制或杀灭皮肤及附属器官（如毛囊、皮脂腺）中病原微生物（如细菌、真菌、支原体等）活性发挥作用的制剂。消毒剂是用于皮肤表面消毒以杀灭或清除传播媒介上病原微生物（如细菌、病毒、真菌等），使其达到无害化标准的制剂。',
  'antiacne-preparations': '是用来治疗痘痘（痤疮）的各种药物。它们通过不同的作用机制，针对痘痘形成的不同环节，比如抑制细菌、减少油脂、疏通毛孔、抗炎等，来达到治疗效果。',
  'antiacne': '抗痤疮药是通过调节毛囊皮脂腺功能、抑制病原微生物增殖、抗炎及修复皮肤屏障等机制，专门用于治疗痤疮（毛囊皮脂腺慢性炎症性疾病）的制剂总称。',
  // 泌尿生殖系统药和性激素新分类描述
  'gynecological-antimicrobial': '妇科抗感染药物是指治疗妇科病原体感染的药物，涵盖抗微生物药（含抗生素、合成抗菌药、抗病毒药）和抗寄生虫药。其作用机制包括抑制病原体生长、杀灭病原体或调节免疫反应。抗菌药物：特指对细菌具有杀灭或抑制作用的药物。',
  'other-gynecological': '用于治疗其他妇科疾病的药物',
  'sex-hormone': '用于调节和补充性激素的药物',
  'androgen': '以睾酮为主，由睾丸间质细胞分泌，促进男性生殖器官发育、精子生成、第二性征（如胡须、喉结）及肌肉骨骼生长，同时影响性欲。女性卵巢及肾上腺皮质亦少量分泌，参与维持生理平衡。',
  'estrogen': '以雌二醇（活性最强）为代表，由卵巢卵泡颗粒细胞分泌，主导女性生殖器官发育、月经周期调节及第二性征（如乳房发育、骨盆增宽）。男性体内少量存在，参与骨密度维持和脂质代谢。',
  'progestogen': '以孕酮为代表，由卵巢黄体和胎盘分泌，主要功能是维持子宫内膜稳定性，支持胚胎着床和妊娠，抑制子宫收缩防止流产，并参与月经周期调节（如转化子宫内膜为分泌期）。',
  'urinary': '用于治疗泌尿系统疾病的药物',

  // 全身激素制剂新分类描述
  'corticotropin-pituitary-hypothalamic': '下丘脑激素：调节垂体激素的合成与释放。垂体激素：直接作用于靶腺（如肾上腺皮质），促进靶腺激素的合成与分泌。类似物：指通过基因工程或化学合成制备的、具有与天然激素相似生物活性的物质（如人工合成的 ACTH 24肽、GnRH 激动剂/拮抗剂等）。',
  'pituitary-hypothalamic': '促皮质素（ACTH）是由垂体前叶嗜碱细胞分泌的含39个氨基酸的多肽类激素，是肾上腺皮质功能的核心调节因子。垂体激素分为腺垂体激素和神经垂体激素。下丘脑激素是由下丘脑神经核团分泌的肽类激素，包括促甲状腺激素释放激素（TRH）、促性腺激素释放激素（GnRH）、生长激素释放激素（GHRH）、促皮质素释放激素（CRH）及抑制性激素（如生长抑素），通过垂体门脉系统调控垂体前叶激素合成，形成"下丘脑-垂体-靶腺"三级调控网络。',
  'glucocorticoid': '全身用皮质激素类指通过口服、注射或吸入等途径给药后，经血液循环广泛分布于全身各组织器官，发挥系统性抗炎、免疫抑制、调节代谢等作用的激素类药物，排除局部用药（如皮肤软膏、滴眼液）。',
  'corticosteroid-systemic': '一类由肾上腺皮质分泌或人工合成的甾体类化合物。具有强大的抗炎、免疫抑制、抗过敏及抗休克作用。',
  'thyroid-hormone': '甲状腺治疗用药通过补充外源性激素、抑制激素合成/释放、调节免疫反应或破坏甲状腺组织等途径，纠正甲状腺功能异常（如亢进、减退、结节、炎症）或相关并发症。',
  'thyroid-therapy': '用于调节甲状腺功能、治疗甲状腺激素分泌异常（过多或过少）及相关疾病的药物。',
  'calcium-steroid': '一类用于调节体内钙内环境的稳定素。其主要作用机制是通过抑制钙内环境中钙的合成和释放，从而调节体内钙浓度，保持钙内环境的稳态。',
  'tetracyclines': '一类具有菲烷基本骨架（氢化骈四苯）的广谱抗生素。其主要药理机制是通过与细菌核糖体的30S亚基特异性结合，阻止氨基酰-tRNA在A位上的联结，从而抑制肽链的延长和细菌蛋白质的合成，属于快速杀灭剂（高浓度时对特定细菌可呈杀菌作用）。',
  'chloramphenicols': '一类具有广谱抗菌活性的酰胺醇类药物。其核心药理机制是通过与细菌核糖体的50S亚基结合，抑制肽酰转移酶的活性，从而阻断细菌蛋白质的合成，发挥抑菌作用。',
  'aminoglycosides': '其作用机制主要是不可逆地结合于细菌核糖体30S亚基，干扰蛋白质合成的起始和全过程，并破坏细菌细胞膜的完整性，对静止期细菌具有快速杀菌作用。此类药物具有浓度依赖性的抗菌活性和明显的抗菌后效应，但存在耳毒性、肾毒性和神经肌肉阻滞等严重不良反应，临床通常需监测血药浓度，并主要用于治疗严重革兰氏阴性杆菌感染，常与β-内酰胺类药物联合使用。',
  'quinolones': '其主要作用机制是通过抑制细菌DNA拓扑异构酶Ⅱ（又称DNA回旋酶）和拓扑异构酶Ⅳ，干扰细菌DNA的复制、转录和修复，从而产生快速杀菌作用。此类药物口服吸收良好，组织穿透力强，但需注意可能存在的软骨毒性、肌腱损伤、中枢神经系统影响以及心电图QT间期延长等不良反应。临床广泛用于泌尿生殖系统、呼吸道、胃肠道及皮肤软组织等多种感染，但因其耐药性增长及潜在严重不良反应，应用需严格把握指征。',
  'polymyxins': '由多粘芽孢杆菌产生的一组环肽类抗生素，临床主要使用多粘菌素B和粘菌素（多粘菌素E）。由于显著的肾毒性和神经毒性，历史上曾较少使用，但近年来已成为治疗多重耐药或泛耐药革兰氏阴性杆菌所致严重感染的最后选择之一，通常需在严密监测下与其他抗菌药物联合应用。',
  'imidazole-derivatives': '咪唑衍生物在医学抗菌领域通常特指硝基咪唑类抗菌药物。其作用机制是药物分子进入病原体后，其硝基在无氧环境中被还原成具有细胞毒性的活性产物，可破坏DNA双链结构，抑制核酸合成，从而杀灭病原体。这类药物对几乎所有专性厌氧菌（包括脆弱拟杆菌）以及滴虫、阿米巴原虫等病原体具有强大的杀灭活性，但对需氧菌无效。临床主要广泛用于治疗各种厌氧菌引起的腹腔、盆腔、口腔等感染，以及外科预防用药，同时也是治疗阴道滴虫病、阿米巴病和贾第鞭毛虫病的一线药物。',
  'nitrofurantoin-derivatives': '此类药物抗菌谱较广，对多数革兰氏阳性菌和革兰氏阴性菌（包括部分耐药菌）均有活性，但对铜绿假单胞菌和变形杆菌作用差。由于口服吸收后全身血药浓度低且存在潜在的神经毒性和溶血风险，其全身应用已受限。',
  'other-antibacterials': '其他类抗菌药物',
  'antifungals': '一类用于抑制或杀灭致病性真菌的药物。临床用于治疗浅部真菌感染（如手足癣）和深部或系统性真菌感染（如念珠菌病、曲霉病），选择药物需依据感染部位、真菌种类及药物特性。此类药物普遍存在不同程度的肝毒性、肾毒性或药物相互作用等风险。',
  'antituberculosis': '一类用于抑制或杀灭结核分枝杆菌、治疗结核病的化学药物；主要用于初治病例的标准联合化疗方案。二线药物如氟喹诺酮类、注射用阿米卡星、对氨基水杨酸等，则在一线药物耐药或不能耐受时使用；抗结核治疗遵循"早期、联合、适量、规律、全程"原则，以最大限度杀灭细菌、防止耐药产生、降低复发。',
  'antileprosy': '一类主要用于抑制和杀灭麻风分枝杆菌，以控制麻风病进展、预防残疾和阻断传播的化学药物。由于单药治疗极易导致耐药，世界卫生组织推荐采用多种药物联合的标准化疗方案。',
  'antivirals': '一类用于抑制病毒复制或调节宿主免疫以治疗病毒感染的化学药物。其作用主要通过干扰病毒生命周期中的特定环节实现，例如阻止病毒吸附与进入宿主细胞、抑制病毒核酸复制与转录、抑制病毒蛋白质合成、或干扰病毒组装与释放。与抗菌药不同，抗病毒药通常不能直接杀灭病毒，且具有高度病毒特异性。由于病毒变异快，易产生耐药性，临床使用需严格把握适应症，并关注其潜在的不良反应。',
  'antiaids': '一类专门用于抑制人类免疫缺陷病毒（HIV）复制、控制艾滋病进展的化学或生物制剂。由于单一用药易致耐药，标准治疗采用多种不同作用机制的药物联合方案，即高效抗逆转录病毒疗法。治疗需终身服药，并强调依从性以维持疗效和防止耐药。',
  'immune-serum': '含特异性抗体的血清，通过免疫动物或康复者血液制备，用于疾病预防、治疗或诊断。主要临床作用为中和毒素（如蛇毒、破伤风毒素）或病原体，抢救危重患者。快速提供抗体保护，用于暴露后预防（如狂犬病、破伤风）。检测特异性抗体辅助疾病诊断（如乙肝、链球菌感染）。在抗体不足时增强免疫力（如免疫缺陷患者）。通过中和毒素减少组织损伤，减轻症状。',
  'immunoglobulin': '是B细胞分泌的具有抗体活性的糖蛋白，存在于血液、体液及外分泌液中，能特异性识别并结合抗原（如病原体、毒素），是体液免疫的核心效应分子。主要临床作用为直接结合病原体或毒素，阻断其感染或毒性作用（如中和病毒、细菌毒素）。标记病原体促进巨噬细胞、中性粒细胞等吞噬清除。通过经典途径激活补体系统，引发炎症反应及细胞裂解（如溶菌、溶血）。调节免疫细胞活性（如抑制过度炎症），维持免疫平衡。通过抗体依赖细胞介导的细胞毒性（ADCC）杀伤肿瘤细胞或病毒感染细胞。外源性免疫球蛋白可快速提供临时免疫保护，用于免疫缺陷或暴露后预防。',
  'vaccine': '疫苗是含有病原体（如细菌、病毒）或其成分（如抗原、毒素）的生物制品，经灭活、减毒、重组等技术处理，保留免疫原性但失去致病性，用于主动诱导机体产生特异性免疫应答。',
  'alkylating-agents': '是细胞毒类药物，作为抗肿瘤药，其通过干扰DNA复制与转录，对淋巴瘤、白血病、肺癌、乳腺癌等多种恶性肿瘤具有直接杀伤作用，常用于恶性淋巴瘤、急性淋巴细胞白血病及多发性骨髓瘤等治疗；作为免疫调节药，可抑制B淋巴细胞和T淋巴细胞活性，阻断体液免疫与细胞免疫反应，用于自身免疫性疾病（如类风湿性关节炎、系统性红斑狼疮）及器官移植排异反应的治疗。',
  'antimetabolites': '通过干扰细胞代谢途径（如核酸合成）抑制肿瘤细胞增殖的药物，常用于治疗白血病、淋巴瘤、乳腺癌、结直肠癌等。',
  'plant-alkaloids': '是源自植物、微生物或海洋生物的天然活性化合物，广泛用于治疗白血病、淋巴瘤、卵巢癌、乳腺癌等恶性肿瘤及类风湿性关节炎、克罗恩病等自身免疫性疾病。',
  'cytotoxic-antibiotics': '是源自微生物（如链霉菌、放线菌）的天然或半合成化合物，作为抗肿瘤药广泛用于实体瘤（如乳腺癌、肺癌）及血液系统恶性肿瘤（如淋巴瘤、白血病）的治疗；同时，部分药物通过调节免疫细胞活性（如抑制T淋巴细胞过度增殖、调节细胞因子分泌）发挥免疫调节作用，用于自身免疫性疾病（如系统性红斑狼疮）或器官移植后免疫抑制治疗。',
  'other-antineoplastic': '其他类抗肿瘤药物',
  'hormones-antagonists': '是调控内分泌信号通路的药物，激素类如糖皮质激素通过抑制炎症因子释放、减少淋巴细胞增殖实现免疫抑制，用于自身免疫病（如系统性红斑狼疮）或移植排异反应；激素拮抗剂如他莫昔芬通过竞争性结合雌激素受体阻断雌激素对乳腺癌细胞的促生长作用，或如雄激素剥夺疗法抑制前列腺癌细胞增殖，同时部分药物通过调节细胞周期、诱导凋亡或影响代谢途径直接抑制肿瘤生长。',
  'immunostimulants': '是能够激活或增强机体免疫系统功能的药物，通过刺激免疫细胞（如T细胞、NK细胞、巨噬细胞）增殖与活性，促进细胞因子（如干扰素、白细胞介素）分泌，提升抗原呈递能力及抗体生成效率，从而增强对肿瘤细胞的识别、杀伤及清除能力，同时可调节免疫平衡，用于肿瘤免疫治疗（如激活抗肿瘤免疫应答）、感染性疾病（如慢性病毒感染）的免疫增强、免疫缺陷状态（如先天性免疫低下）的纠正及疫苗佐剂增强免疫效果。',
  'immunosuppressants': '是调控免疫系统活性以抑制过度免疫反应或维持免疫平衡的药物，通过抑制T/B淋巴细胞增殖、减少细胞因子分泌、阻断抗原呈递或信号传导通路，降低免疫细胞对肿瘤细胞的识别与攻击能力，同时用于控制自身免疫性疾病、预防器官移植后排斥反应及治疗过敏性疾病。',
  'antiinflammatory-antirheumatic': '抗盐药在肌肉骨骼系统中主要指双膦酸盐类药物（如阿仑膦酸钠、唑来膦酸），通过特异性结合骨骼羟基磷灰石抑制破骨细胞活性，减少骨吸收并促进骨形成，提升骨密度，用于治疗骨质疏松、骨转移癌及高钙血症，降低骨折风险，保护骨骼结构；抗风湿药涵盖非甾体抗炎药（如布洛芬、双氯芬酸）、糖皮质激素、传统抗风湿药（如甲氨蝶呤、柳氮磺吡啶）及生物制剂等，通过抑制炎症介质、调节免疫反应或延缓关节破坏，缓解风湿病（如类风湿关节炎、骨关节炎）的疼痛、肿胀及功能障碍，控制病情进展，减少关节损伤。',
  'joint-muscle-topical': '是直接作用于疼痛部位的外用药物，通过皮肤渗透在局部发挥药效，主要作用包括抑制局部炎症介质（如前列腺素）合成以减轻炎症反应，阻断神经末梢疼痛信号传导以快速缓解关节或肌肉的急性、慢性疼痛及肿胀，改善局部血液循环促进组织修复，同时因药物主要在局部吸收，全身暴露量低，可减少口服或注射药物可能引发的胃肠道刺激、肝肾负担等全身性副作用，适用于骨关节炎、肌肉劳损、扭伤等局部疼痛症状的对症治疗。',
  'antigout': '是针对痛风及高尿酸血症治疗的药物，通过抑制尿酸生成、促进尿酸排泄或控制急性炎症等机制，降低血尿酸水平，预防尿酸盐结晶沉积引发的关节炎症、痛风石形成及肾脏损害，既用于急性痛风发作的镇痛消炎，也用于慢性期维持血尿酸达标以减少复发，',
  'bone-therapy': '是针对骨骼代谢异常及骨骼疾病（如骨质疏松、骨软化症、骨转移癌、Paget病等）的药物，通过调节骨形成与骨吸收的平衡、改善钙磷代谢或直接作用于病变部位发挥作用。',
  'other-musculoskeletal': '其他用于肌肉骨骼运动系统疾病用药。',
  'antiparasitic': '是专门用于预防、治疗或控制寄生虫感染的化学或生物制剂，通过干扰寄生虫的代谢、繁殖、运动或存活机制发挥作用；既用于急性感染的快速控制，也用于慢性感染的长期管理，部分药物兼具预防作用（如乙胺嘧啶预防疟疾），需注意不同寄生虫对药物敏感性差异及耐药性问题。',
  'nasal-medication': '是专为鼻腔局部给药设计的药物制剂，通过直接作用于鼻腔黏膜发挥治疗作用，可快速缓解鼻塞、流涕、打喷嚏等鼻部症状，用于过敏性鼻炎、急慢性鼻炎、鼻窦炎、鼻息肉术后管理等，部分药物兼具抗炎、抗水肿及调节黏膜免疫功能，因局部给药全身吸收少，副作用相对较小，但需注意长期使用可能引发黏膜萎缩、药物性鼻炎等风险，需严格遵循用药指征与剂量。',
  'inhaled-adrenergics': '是专为呼吸道局部给药设计的拟交感神经药物，通过激活气道平滑肌及肥大细胞表面的β2肾上腺素受体发挥作用——主要机制包括快速松弛支气管平滑肌以扩张气道、抑制肥大细胞释放炎症介质（如组胺、白三烯）、降低血管通透性减少黏膜水肿、促进纤毛运动清除分泌物，从而有效缓解哮喘、慢性阻塞性肺疾病（COPD）等引起的急性支气管痉挛、喘息、呼吸困难等症状。',
  'other-inhaled-obstructive': '治疗阻塞性气道疾病的其他吸入药物指除肾上腺素能类药外，通过吸入给药直接作用于呼吸道、用于控制哮喘及慢性阻塞性肺疾病（COPD）等阻塞性气道疾病的药物。',
  'systemic-adrenergics': '是通过口服、注射等途径进入血液循环，作用于全身肾上腺素受体的药物，常用于严重过敏反应、休克、心脏衰竭、支气管痉挛等急重症的紧急救治或短期支持治疗，需注意其心血管刺激性强、可能引发心律失常、高血压、头痛等副作用，需严格掌握适应症、剂量及用药途径，避免在高血压、冠心病、甲亢等患者中滥用，需密切监测生命体征及药物反应。',
  'other-systemic-adrenergics': '其他全身用药物',
  'other-respiratory': '其他类呼吸系统药物',
  'antihistamine-systemic': '是通过口服、注射等全身途径给药，主要作用于组胺H1受体的药物，通过阻断组胺与H1受体结合，抑制组胺引发的血管扩张、平滑肌痉挛、腺体分泌增加等过敏反应，从而快速缓解过敏性鼻炎（鼻塞、流涕、打喷嚏）、荨麻疹（皮肤瘙痒、风团）、过敏性结膜炎（眼痒、红肿）及过敏性哮喘等疾病的典型症状。',
  'ophthalmic-antiinfective': '是专门用于预防和治疗眼部感染性疾病的化学或生物制剂，通过直接作用于病原体或增强眼部防御机制发挥作用。',
  'otologic': '是专门针对耳部疾病设计的药物，通过局部滴耳、喷鼻、口服或注射等途径给药，主要作用于外耳、中耳或内耳结构，发挥抗感染、抗炎、改善循环、营养神经、调节平衡或缓解症状等作用',
  'antidote': '解毒药是专门用于解除或减轻毒物、药物及毒素对机体毒性作用的药物，通过化学中和、物理吸附、促进排泄或竞争受体等机制发挥作用；营养药则是用于补充人体必需营养素、维持或改善营养状态的药物，通过提供维生素（如维生素C预防坏血病、维生素D促进钙吸收）、矿物质（如钙剂治疗骨质疏松、铁剂纠正缺铁性贫血）、氨基酸（如支链氨基酸用于肝性脑病）、脂肪酸（如ω-3脂肪酸调节血脂）等成分，满足机体代谢需求，促进组织修复，增强免疫功能，预防或治疗营养缺乏相关疾病。',
  'ophthalmic-antiinflammatory': '是专门用于减轻眼部炎症反应的药物，通过抑制炎症介质释放、减少血管扩张及细胞浸润等机制发挥作用，主要涵盖非甾体抗炎药、糖皮质激素及部分抗生素，可快速缓解结膜炎、角膜炎、巩膜炎、虹膜睫状体炎、术后炎症等引起的眼部红肿、疼痛、瘙痒、分泌物增多等症状，促进组织修复并预防并发症，',
  'ophthalmic-glaucoma-miotics': '专门用于降低眼内压、保护视神经免受损伤的药物，通过调节房水生成、排出或改善眼内血液循环等机制发挥作用的药物',
  'ophthalmic-mydriatics-cycloplegics': '是用于眼科检查、治疗或手术准备的药物',
  'cough-cold': '是针对感冒及咳嗽症状设计的复方或单方药物，通过多药物协同作用快速缓解感冒引起的咳嗽、鼻塞、流涕、发热、头痛、肌肉酸痛等症状，多为非处方药便于自我药疗',
  'beta-lactamase-sensitive-penicillins': '一类容易被细菌产生的β-内酰胺酶水解而失活的青霉素类药物',
  'broad-spectrum-penicillins': '指抗菌谱比天然青霉素（如青霉素G）更广的青霉素类药物，主要特点是对多数革兰氏阳性菌、部分革兰氏阴性杆菌（如大肠埃希菌、沙门氏菌、流感嗜血杆菌）及部分厌氧菌均具有活性，但对β-内酰胺酶不稳定（易被耐药菌产生的酶破坏）。',
  'beta-lactamase-resistant-penicillins': '一类通过化学结构改造，使其对细菌产生的β-内酰胺酶稳定的青霉素类抗生素。其核心作用是能抵抗金黄色葡萄球菌等产酶菌对药物的水解，从而保持抗菌活性。这类药物主要用于治疗产β-内酰胺酶的葡萄球菌感染，但对不产酶的革兰氏阳性菌的抗菌作用不及普通青霉素，对多数革兰氏阴性菌作用微弱。',
  'beta-lactamase-inhibitors': '一类能够不可逆地或竞争性地抑制细菌产生的β-内酰胺酶活性的药物。其核心作用是与不耐酶的β-内酰胺类抗生素（如青霉素、头孢菌素）联用，通过保护后者免受酶的水解破坏，从而恢复并扩大其抗菌谱，增强抗菌效力。这类抑制剂本身抗菌活性微弱，临床主要应用其复方制剂，以治疗由产酶耐药菌引起的感染。',
  'first-generation-cephalosporins': '是头孢类抗生素中早期开发的品种，主要作用于多数革兰氏阳性球菌（除耐甲氧西林葡萄球菌及肠球菌外），包括对青霉素敏感及耐青霉素的金黄色葡萄球菌。其对革兰氏阴性杆菌作用较差，仅对部分大肠埃希菌、肺炎克雷伯菌等有一定活性。这类药物对β-内酰胺酶稳定性较第二、三代差，且有一定肾毒性，临床主要用于敏感菌所致的轻中度感染，如呼吸道、皮肤软组织感染等。',
  'second-generation-cephalosporins': '其作用特点是增强了对部分革兰氏阴性杆菌（如流感嗜血杆菌、大肠埃希菌、变形杆菌）的抗菌活性，同时对革兰氏阳性菌的活性与第一代相似或略弱。此类药物对细菌产生的β-内酰胺酶比第一代更稳定，肾毒性也相对较低。代表药物包括头孢呋辛、头孢克洛、头孢替安等。临床主要适用于敏感菌所致的呼吸道、泌尿道、腹腔及皮肤软组织等感染。',
  'third-generation-cephalosporins': '其作用特点是抗菌谱更广，对革兰氏阴性杆菌（包括肠杆菌科细菌、铜绿假单胞菌等）的抗菌活性显著增强，且对多数β-内酰胺酶高度稳定。相比之下，其对革兰氏阳性球菌（如葡萄球菌）的活性普遍低于第一、二代。此类药物肾毒性低，穿透力强，临床广泛用于治疗严重的革兰氏阴性菌所致腹腔、呼吸道、泌尿道、中枢神经系统及败血症等感染。',
  'fourth-generation-cephalosporins': '其作用特点是兼具了第三代对革兰氏阴性杆菌的强大抗菌活性，并显著增强了对革兰氏阳性球菌（特别是耐青霉素肺炎链球菌）的活性，同时对多种β-内酰胺酶（包括AmpC酶）具有高度稳定性，不易诱导细菌产生耐药。其分子结构使其能更快穿透革兰氏阴性菌外膜，与青霉素结合蛋白结合力更强，临床主要用于治疗由多重耐药革兰氏阴性杆菌、耐青霉素肺炎链球菌等引起的中重度感染。',
  'monobactams': '常指以氨曲南为代表的β-内酰胺类抗生素。其作用特点是对革兰氏阴性需氧杆菌（包括肠杆菌科、铜绿假单胞菌、流感嗜血杆菌等）具有强大的抗菌活性，但对革兰氏阳性菌和厌氧菌无效。其对革兰氏阴性菌产生的β-内酰胺酶高度稳定，且与青霉素类和头孢菌素类交叉过敏反应发生率低。临床主要用于治疗敏感革兰氏阴性杆菌所致的下呼吸道、泌尿道、腹腔、皮肤软组织感染及败血症。',
  'carbapenems-penems': '其作用特点是具有极广的抗菌谱，对绝大多数革兰氏阳性菌、革兰氏阴性菌（包括多重耐药的肠杆菌科细菌、铜绿假单胞菌等）和厌氧菌均具有强大杀菌活性，且对大多数β-内酰胺酶（包括超广谱β-内酰胺酶和AmpC酶）高度稳定，但通常对耐甲氧西林金黄色葡萄球菌和嗜麦芽窄食单胞菌天然无效。临床主要作为治疗严重、复杂、难治性感染及重症医院获得性感染的最后防线药物。而青霉烯类（如法罗培南）抗菌谱相对较窄，通常口服用于轻中度社区获得性感染。',
  'sulfonamides': '一类化学合成的抑菌剂，通过与细菌的竞争性拮抗作用，抑制其叶酸代谢而起效。磺胺类药物作为对氨基苯甲酸的结构类似物，竞争性地与二氢叶酸合成酶结合，阻止细菌合成二氢叶酸，进而妨碍四氢叶酸生成，最终抑制细菌核酸和蛋白质合成。其抗菌谱较广，对部分革兰氏阳性菌和革兰氏阴性菌有抑制作用，但对厌氧菌无效。代表药物包括磺胺甲噁唑、磺胺嘧啶等。鉴于细菌耐药普遍，目前临床主要用于特定感染（如与甲氧苄啶联用治疗尿路感染、肺孢子菌肺炎，以及磺胺嘧啶用于治疗流行性脑脊髓膜炎）或局部用药。使用时需注意过敏反应、结晶尿及血液系统不良反应等。',
  'macrolides': '一类具有14至16元大环内酯结构的抗生素。其通过与细菌核糖体50S亚基可逆性结合，抑制细菌蛋白质合成，主要发挥抑菌作用，高浓度时对敏感菌也可杀菌。其抗菌谱主要覆盖革兰氏阳性球菌（如葡萄球菌、链球菌）、部分革兰氏阴性球菌（如脑膜炎奈瑟菌）以及非典型病原体（如支原体、衣原体、军团菌）。除抗菌作用外，某些品种还具有抗炎和免疫调节等非抗菌活性。临床广泛用于呼吸道、皮肤软组织等社区获得性感染，尤其适用于青霉素过敏患者或非典型病原体感染。',
  'lincosamides': '一类由链霉菌产生的抗生素，主要包含林可霉素及其半合成衍生物克林霉素。通过不可逆地结合于细菌核糖体50S亚基，抑制蛋白质合成，通常为抑菌剂，高浓度时对某些敏感菌可具杀菌作用。抗菌谱较窄，主要针对革兰氏阳性需氧球菌（如葡萄球菌、链球菌，但肠球菌通常耐药）和大多数厌氧菌（包括脆弱拟杆菌），但对需氧革兰氏阴性杆菌无效。其中克林霉素的抗菌活性优于林可霉素。临床主要用于治疗敏感菌引起的骨关节感染、腹腔及盆腔厌氧菌混合感染，以及作为青霉素过敏患者的替代选择。'
};

// 父类别名称映射
const parentCategoryNames: Record<string, string> = {
  'anti-peptic ulcer': '消化系统药物',
  'digestive-aid': '消化系统药物',
  'gastrointestinal-antispasmodic': '消化系统药物',
  'prokinetic-antiemetic': '消化系统药物',
  'antidiarrheal-laxative': '消化系统药物',
  'intestinal-microecology': '消化系统药物',
  'hepatobiliary-disease': '消化系统药物',
  'hepaticencephalopathy': '治疗肝胆疾病药',
  'hepatitis-adjuvant': '治疗肝胆疾病药',
  'choleretic': '治疗肝胆疾病药',
  'pancreatitis-therapy': '消化系统药物',
  'other-digestive': '消化系统药物',
  'oral-preparation': '消化系统药物',
  'antacid': '抗消化性溃疡病',
  'h2-receptor-antagonist': '抗消化性溃疡病',
  'proton-pump-inhibitor': '抗消化性溃疡病',
  'gastric-mucosa-protective': '抗消化性溃疡病',
  'prostaglandin': '抗消化性溃疡病',
  'other-ulcer': '抗消化性溃疡病',
  'insulin': '糖尿病药物',
  'short-acting-insulin': '胰岛素类药物',
  'intermediate-acting-insulin': '胰岛素类药物',
  'premixed-insulin': '胰岛素类药物',
  'biguanides': '口服降血糖药',
  'sulfonylureas': '口服降血糖药',
  'alpha-glucosidase-inhibitors': '口服降血糖药',
  'thiazolidinediones': '口服降血糖药',
  'dpp4-inhibitors': '口服降血糖药',
  'oral-hypoglycemic': '糖尿病药物',
  'antithrombotic': '血液和造血系统药物',
  'antihemorrhagic': '血液和造血系统药物',
  'antianemic': '血液和造血系统药物',
  'cardiac-disease-therapy': '心血管系统药物',
  'cardiotonic': '心血管系统药物',
  'other-cardiac-stimulant': '心血管系统药物',
  'vasodilator': '心血管系统药物',
  'other-cardiac-medications': '心血管系统药物',
  'antiarrhythmic': '心血管系统药物',
  'antihypertensive': '心血管系统药物',
  'central-antiadrenergic': '心血管系统药物',
  'peripheral-antiadrenergic': '心血管系统药物',
  'small-artery-smooth-muscle': '心血管系统药物',
  'diuretic': '心血管系统药物',
  'peripheral-vasodilator': '心血管系统药物',
  'vascular-protector': '心血管系统药物',
  'non-selective-receptor-antagonist': '心血管系统药物',
  'selective-receptor-antagonist': '心血管系统药物',
  'alpha-beta-receptor-antagonist': '心血管系统药物',
  'calcium-antagonist': '心血管系统药物',
  'vascular-selective-calcium-antagonist': '心血管系统药物',
  'cardiac-selective-calcium-antagonist': '心血管系统药物',
  // 九、作用于肾素-血管紧张素系统的药物
  'renin-angiotensin-system-agents': '心血管系统药物',
  // 十、血管紧张素I受体拮抗剂
  'angiotensin-receptor-antagonist': '心血管系统药物',
  // 十一、调节血脂药
  'lipid-regulating-drugs': '心血管系统药物',
  'hmg-coa-reductase-inhibitor': '心血管系统药物',
  'fibrates': '心血管系统药物',
  'other-lipid-regulating-drugs': '其他用于调节血脂的药物',
  // 皮肤科药物新分类父类别映射
  'emollient-protective': '皮肤科药物',
  'emollient': '润肤剂和保护剂类',
  'wound-ulcer-therapy': '皮肤科药物',
  'wound-ulcer': '治疗伤口和溃疡药',
  'psoriasis-therapy': '皮肤科药物',
  'antipsoriatic': '治疗银屑病药',
  'antibacterial-chemotherapeutic': '皮肤科药物',
  'antifungal-dermatology': '皮肤病用抗菌药和化疗药物',
  'antibiotic-dermatology': '皮肤病用抗菌药和化疗药物',
  'corticosteroid-dermatology': '皮肤病用抗菌药和化疗药物',
  'vitamins': '营养补充剂',
  'minerals': '营养补充剂',
  'blood-substitute': '血液和造血系统药物',
  'blood-products': '血液和造血系统药物',
  'electrolyte-solution': '血液和造血系统药物',
  'parenteral-nutrition': '血液和造血系统药物',
  'other-blood-substitute': '血液和造血系统药物',
  'electrolyte-affecting': '血液和造血系统药物',
  'other-hematology': '血液和造血系统药物',
  'dermatological-medications': '皮肤科药物',
  'antipruritic': '皮肤科用药指依据《中国药典》四部通用技术要求，专用于皮肤疾病诊断、治疗或预防的药物制剂总称。',
  'other-dermatology': '皮肤科用药',
  'antimicrobial-disinfectant': '皮肤科药物',
  'antiacne-preparations': '皮肤科药物',
  'antiacne': '抗痤疮制剂',
  // 泌尿生殖系统药和性激素新分类父类别映射
  'gynecological-antimicrobial': '泌尿生殖系统药和性激素',
  'other-gynecological': '泌尿生殖系统药和性激素',
  'sex-hormone': '泌尿生殖系统药和性激素',
  'androgen': '雄激素',
  'estrogen': '雌激素',
  'progestogen': '孕激素',
  'urinary': '泌尿药',
  // 全身激素制剂新分类父类别映射
  'corticotropin-pituitary-hypothalamic': '全身激素制剂',
  'pituitary-hypothalamic': '促皮质素，垂体和下丘脑激素及类似物',
  'parathyroid': '促皮质素，垂体和下丘脑激素及类似物',
  'growth-hormone': '促皮质素，垂体和下丘脑激素及类似物',
  'corticosteroid-systemic': '全身用皮质激素',
  'thyroid-therapy': '甲状腺治疗用药',
  'calcium-steroid': '钙内环境稳定素'
};

// 计算过滤后的药品列表
const filteredDrugs = computed(() => {
  if (!searchQuery.value.trim()) {
    return drugs.value;
  }
  
  const query = searchQuery.value.toLowerCase();
  return drugs.value.filter(drug => 
    drug.name.toLowerCase().includes(query) ||
    drug.genericName.toLowerCase().includes(query) ||
    drug.brief.toLowerCase().includes(query)
  );
});

// 计算排序后的药品列表
const sortedFilteredDrugs = computed(() => {
  const result = [...filteredDrugs.value];
  
  if (sortBy.value === 'common') {
    // 先显示常用药物，然后按名称排序
    return result.sort((a, b) => {
      if (a.isCommon && !b.isCommon) return -1;
      if (!a.isCommon && b.isCommon) return 1;
      return a.name.localeCompare(b.name);
    });
  } else {
    // 按名称排序
    return result.sort((a, b) => a.name.localeCompare(b.name));
  }
});

// 导航到药品详情页
const navigateToDetail = (drugId: string) => {
  router.push(`/drug-detail/${drugId}`);
};
// 获取药品图标路径
const getDrugIconPath = (iconType: string) => {
  switch (iconType) {
    case 'otc':
      return '/src/picture/otc-jia.png';
    case 'rx':
      return '/src/picture/rx.png';
    default:
      return '';
  }
};

// 处理图片加载失败
const handleImageError = (event: Event) => {
  const target = event.target as HTMLImageElement;
  target.style.display = 'none';
};


// 加载药品列表数据
const loadDrugList = () => {
  // 从路由参数获取类别ID
  const categoryId = route.params.id as string;
  
  // 设置类别名称（实际应该从API获取）
  const categoryNames: Record<string, string> = {
   'anti-peptic-ulcer': '抗消化性溃疡病',
  'digestive-aid': '助消化药',
  'gastrointestinal-antispasmodic': '胃肠解痉药',
  'prokinetic-antiemetic': '促肠胃动力药和止吐药催吐药',
  'antidiarrheal-laxative': '止泻药与泻药',
  'intestinal-microecology': '肠道微生态药',
  'hepatobiliary-disease': '治疗肝胆疾病药',
  'hepaticencephalopathy': '治肝性脑疾病药',
  'hepatitis-adjuvant': '治疗肝炎辅助药',
  'choleretic': '利胆药',
  'pancreatitis-therapy': '治疗胰腺炎药',
  'antacid': '抗酸药',
  'h2-receptor-antagonist': 'H2受体阻断药',
  'proton-pump-inhibitor': '质子泵抑制药',
  'gastric-mucosa-protective': '胃粘膜保护药',
  'prostaglandin': '前列腺素药',
  'other-ulcer': '其他',
  'vitamins': '维生素',
  'minerals': '矿物质补充剂',
  'blood-substitute': '血液代用品和灌注液',
  'blood-products': '血液和相关制品',
  'electrolyte-solution': '影响电解质平衡的溶液','parenteral-nutrition': '胃肠外营养液',
  'other-blood-substitute': '其他',
  'electrolyte-affecting': '影响电解质的药物',
  'other-hematology': '其他',
  'other-digestive': '其它',
    'oral-preparation': '口腔制剂',
    'insulin': '胰岛素类药物',
  'short-acting-insulin': '短效胰岛素及其类似物',
  'intermediate-acting-insulin': '中效胰岛素及其类似物',
  'premixed-insulin': '预混胰岛素及其类似物',
  'biguanides': '双胍类',
  'sulfonylureas': '磺酰脲类衍生物',
  'alpha-glucosidase-inhibitors': 'α-葡萄糖苷酶抑制剂',
  'thiazolidinediones': '噻唑啉二酮类',
  'dpp4-inhibitors': '二肽基肽酶-4(DPP-4)抑制剂',
  'oral-hypoglycemic': '口服降血糖药',
    'antithrombotic': '抗血栓形成药',
    'antihemorrhagic': '抗出血药',
    'antianemic': '抗贫血药',
    'cardiac-disease-therapy': '心脏疾病治疗药',
    'cardiotonic': '强心药',
    'other-cardiac-stimulant': '其他心脏兴奋药',
    'vasodilator': '血管扩张药',
    'other-cardiac-medications': '其他心脏疾病用药',
    'antiarrhythmic': '抗心律失常药',
    'antihypertensive': '抗高血压药',
    'central-antiadrenergic': '中枢作用的抗肾上腺素能药',
    'peripheral-antiadrenergic': '外周作用的抗肾上腺素能药',
    'small-artery-smooth-muscle': '作用于小动脉平滑肌的药物',
    'diuretic': '利尿剂',
    'peripheral-vasodilator': '周围血管扩张药',
    'vascular-protector': '血管保护剂',
    'non-selective-receptor-antagonist': '非选择性受体拮抗剂',
    'selective-receptor-antagonist': '选择性受体拮抗剂',
    'alpha-beta-receptor-antagonist': 'α和β受体拮抗剂',
    'calcium-antagonist': '钙拮抗剂',
    'vascular-selective-calcium-antagonist': '主要作用于血管的选择性钙拮抗剂',
    'cardiac-selective-calcium-antagonist': '直接作用于心脏的选择性钙拮抗剂',
    'renin-angiotensin-system-agents': '作用于肾素-血管紧张素系统的药物',
    'angiotensin-receptor-antagonist': '血管紧张素I受体拮抗剂',
    'lipid-regulating-drugs': '调节血脂药',
    'hmg-coa-reductase-inhibitor': '羟甲戊二酰辅酶A还原酶抑制剂',
    'fibrates': '贝特类',
    'other-lipid-regulating-drugs': '其他调节血脂药',
    // 皮肤科药物新分类名称映射
    'emollient-protective': '润肤剂和保护剂类',
    'emollient': '润肤药和护肤药',
    'wound-ulcer-therapy': '治疗伤口和溃疡药',
    'wound-ulcer': '创伤和溃疡治疗药',
    'psoriasis-therapy': '治疗银屑病药',
    'antipsoriatic': '抗银屑病药',
    'antibacterial-chemotherapeutic': '皮肤病用抗菌药和化疗药物',
    'antifungal-dermatology': '皮肤病用抗真菌药',
    'antibiotic-dermatology': '皮肤病用抗生素',
    'corticosteroid-dermatology': '皮质甾体激素类皮肤病治疗药',
    'dermatological-medications': '皮肤科用药',
    'antipruritic': '皮肤科用药',
    'other-dermatology': '其它治疗皮肤病药物',
    'antimicrobial-disinfectant': '抗菌剂和消毒剂',
    'antiacne-preparations': '抗痤疮制剂',
    'antiacne': '抗痤疮药',
    // 泌尿生殖系统药和性激素新分类名称映射
    'gynecological-antimicrobial': '妇产抗感染药和抗菌药',
    'other-gynecological': '其他妇科用药',
    'sex-hormone': '性激素',
    'androgen': '雄激素',
    'estrogen': '雌激素',
    'progestogen': '孕激素',
    'urinary': '泌尿药',
    // 全身激素制剂新分类名称映射
    'corticotropin-pituitary-hypothalamic': '促皮质素，垂体和下丘脑激素及类似物',
    'pituitary-hypothalamic': '促皮质素，垂体和下丘脑激素及类似物',
    'glucocorticoid': '全身用皮质激素类',
    'corticosteroid-systemic': '全身用皮质激素类',
    'thyroid-therapy': '甲状腺治疗用药',
    'calcium-steroid': '钙内环境稳定素',
    'tetracyclines': '四环素类',
  'chloramphenicols': '氯霉素类',
  'aminoglycosides': '氨基糖苷类抗菌药',
  'quinolones': '喹诺酮类抗菌药',
  'polymyxins': '多粘菌素类',
  'imidazole-derivatives': '咪唑衍生物',
  'nitrofurantoin-derivatives': '硝基呋喃衍生物',
  'other-antibacterials': '其他抗菌药',
  'antifungals': '抗真菌药',
  'antituberculosis': '治疗结核病药',
  'antileprosy': '治疗麻风病药',
  'antivirals': '抗病毒药',
  'antiaids': '抗艾滋病感染药',
  'immune-serum': '免疫血清',
  'immunoglobulin': '免疫球蛋白',
  'vaccine': '疫苗',
  'alkylating-agents': '烷化剂',
  'antimetabolites': '抗代谢药',
  'plant-alkaloids': '植物生物碱及其他天然药物',
  'cytotoxic-antibiotics': '细胞毒类抗生素及相关药物',
  'other-antineoplastic': '其他抗肿瘤药',
  'hormones-antagonists': '激素类及激素拮抗剂',
  'immunostimulants': '免疫兴奋剂',
  'immunosuppressants': '免疫抑制剂',
  'antiinflammatory-antirheumatic': '抗盐和抗风湿药',
  'joint-muscle-topical': '关节和肌肉痛局部用药',
  'antigout': '抗痛风药',
  'bone-therapy': '治疗骨病药',
  'other-musculoskeletal': '其他肌肉-骨骼系统疾病用药',
  'antiparasitic': '抗寄生虫药物',
  'nasal-medication': '鼻部制剂',
  'inhaled-adrenergics': '吸入用肾上腺素能类药',
  'other-inhaled-obstructive': '治疗阻塞性气道疾病的其他吸入药物',
  'systemic-adrenergics': '全身用肾上腺素类药',
  'other-systemic-adrenergics': '其他全身用药物',
  'other-respiratory': '其他呼吸系统药物',
  'antihistamine-systemic': '全身用抗组胺药',
  'ophthalmic-antiinfective': '抗感染药',
  'ophthalmic-antiinflammatory': '抗炎药',
  'ophthalmic-glaucoma-miotics': '抗青光眼制剂和缩瞳剂',
  'ophthalmic-mydriatics-cycloplegics': '散瞳药及睫状肌麻醉药',
  'cough-cold': '咳嗽和感冒制剂',
  'beta-lactamase-sensitive-penicillins': '对β-内酰胺酶敏感的青霉素',
  'broad-spectrum-penicillins': '广谱青霉素类',
  'beta-lactamase-resistant-penicillins': '对β-内酰胺酶耐受的青霉素',
  'beta-lactamase-inhibitors': '内酰胺酶抑制剂',
  'first-generation-cephalosporins': '第一代头孢菌素',
  'second-generation-cephalosporins': '第二代头孢菌素',
  'third-generation-cephalosporins': '第三代头孢菌素',
  'fourth-generation-cephalosporins': '第四代头孢菌素',
  'monobactams': '单酰胺类',
  'carbapenems-penems': '碳青霉烯类和青霉烯类',
  'sulfonamides': '磺胺类',
  'macrolides': '大环内酯类',
  'lincosamides': '林可胺类',
  'otologic': '耳科用药',
  'antidote': '解毒药和营养药'
  };
  
  // 特殊处理other-oral-hypoglycemic类别
  if (categoryId === 'other-oral-hypoglycemic') {
    categoryName.value = '其他';
    subcategoryDescription.value = '其他口服降血糖药';
  } else if (categoryId === 'antifibrinolytic') {
    categoryName.value = '抗纤维蛋白溶解药';
    subcategoryDescription.value = '一类通过抑制人体纤溶系统（即溶解血栓的系统）来止血的药物。它们不会促进新的血栓形成，而是帮助稳定已形成的止血栓块，从而达到减少出血的目的。';
  } else if (categoryId === 'vitamin-k-hemostatic') {
    categoryName.value = '维生素K和其他止血药';
    subcategoryDescription.value = '维生素K是一种脂溶性维生素，其核心作用是作为肝脏合成多种凝血因子（II、VII、IX、X）和抗凝蛋白（如蛋白C、S）所必需的辅酶。没有它，这些凝血因子无法具有生理活性，会导致凝血功能障碍。';
  } else if (categoryId === 'iron-preparations') {
    categoryName.value = '铁制剂';
    subcategoryDescription.value = '一类用于预防和治疗铁缺乏症，特别是缺铁性贫血的药物。其核心是通过补充铁元素，作为合成血红蛋白的必需原料来纠正贫血。';
  } else if (categoryId === 'vitamin-b12-folic-acid') {
    categoryName.value = '维生素B12和叶酸';
    subcategoryDescription.value = '在医学领域，作为抗贫血药的维生素B₁₂和叶酸，是治疗巨幼细胞性贫血的两种关键、且必须协同使用的维生素。它们共同作为细胞DNA合成过程中的必需辅酶，任何一者缺乏都会导致红细胞成熟障碍，引发贫血。';
  } else {
    categoryName.value = categoryNames[categoryId] || '药品列表';
    subcategoryDescription.value = categoryDescriptions[categoryId] || '暂无详细描述';
  }
  parentCategoryName.value = parentCategoryNames[categoryId] || '其他类别';
  
  // 模拟药品数据（实际应该从API获取）
  // 根据不同的categoryId返回不同的药品列表
  let mockDrugs: Drug[] = [];

  // 如果是血液制品类别，返回指定的5种药品
  // 如果是胃肠外营养液类别，返回特定的药品
  if (categoryId === 'parenteral-nutrition') {
    mockDrugs = [
      {
        id: `drug-${categoryId}-1`,
        name: '50% 葡萄糖注射液',
        genericName: '高渗葡萄糖注射液',
        icon: 'rx',
        brief: '用于提供能量和液体，适用于无法经口进食的患者',
        categoryId,
        isCommon: true,
        warnings: ['高血糖患者慎用', '静脉注射时避免外渗']
      },
      {
        id: `drug-${categoryId}-2`,
        name: '复方氨基酸注射液',
        genericName: '氨基酸补充液',
        icon: 'rx',
        brief: '提供必需氨基酸，用于营养支持',
        categoryId,
        isCommon: true,
        warnings: ['严重肝肾功能不全者禁用']
      },
      {
        id: `drug-${categoryId}-3`,
        name: '脂肪乳注射液',
        genericName: '脂肪乳剂',
        icon: 'rx',
        brief: '提供脂肪酸和能量，适用于长期肠外营养患者',
        categoryId,
        isCommon: false,
        warnings: ['严重高脂血症患者禁用']
      }
    ]
  }
  if (categoryId === 'blood-products') {
    mockDrugs = [
      { 
        id: `drug-${categoryId}-1`,
        name: '右旋糖酐(20、40、70)氯化钠右旋糖酐(20、40、70)葡萄糖(注射剂）',
        genericName: '右旋糖酐注射液',
        icon: 'rx',
        brief: '血容量扩充剂，用于治疗休克、改善微循环',
        categoryId,
        isCommon: true,
        warnings: ['充血性心力衰竭患者慎用', '严重血小板减少患者禁用']
      },
      { 
        id: `drug-${categoryId}-2`,
        name: '琥珀酰明胶(注射剂)',
        genericName: '琥珀酰明胶注射液',
        icon: 'rx',
        brief: '血浆代用品，用于补充血容量',
        categoryId,
        isCommon: true,
        warnings: ['过敏体质者慎用', '严重肝肾功能不全患者禁用']
      },
      { 
        id: `drug-${categoryId}-3`,
        name: '羟乙基淀粉(200/0.5)氯化钠',
        genericName: '羟乙基淀粉(200/0.5)氯化钠注射液',
        icon: 'rx',
        brief: '血容量扩充剂，用于治疗和预防血容量不足',
        categoryId,
        isCommon: false,
        warnings: ['严重充血性心力衰竭患者禁用', '肾功能衰竭患者禁用']
      },
      { 
        id: `drug-${categoryId}-4`,
        name: '羟乙基淀粉(130/0.4)氯化钠(注射剂)',
        genericName: '羟乙基淀粉(130/0.4)氯化钠注射液',
        icon: 'rx',
        brief: '血容量扩充剂，用于改善微循环',
        categoryId,
        isCommon: false,
        warnings: ['严重肾功能不全患者禁用', '出血性疾病患者慎用']
      },
      { 
        id: `drug-${categoryId}-5`,
        name: '人血白蛋白(注射剂)',
        genericName: '人血白蛋白注射液',
        icon: 'rx',
        brief: '用于治疗低蛋白血症、休克等',
        categoryId,
        isCommon: true,
        warnings: ['过敏体质者慎用', '严重贫血患者禁用']
      }
    ];
  }
  // 如果是抗酸药类别，返回指定的11种药品
  if (categoryId === 'antacid') {
    mockDrugs = [
      {
        id: `drug-${categoryId}-1`,
        name: '氢氧化铝',
        genericName: '氢氧化铝',
        icon: 'otc',
        brief: '用于中和胃酸，缓解胃酸过多引起的胃痛、胃灼热感',
        categoryId,
        isCommon: true,
        warnings: ['肾功能不全患者慎用', '长期使用可能导致便秘']
      },
      {
        id: `drug-${categoryId}-2`,
        name: '氢氧化铝+氢氧化镁',
        genericName: '氢氧化铝复合制剂',
        icon: 'otc',
        brief: '复方抗酸药，中和胃酸作用强，副作用小',
        categoryId,
        isCommon: true,
        warnings: ['肾功能不全患者慎用']
      },
      {
        id: `drug-${categoryId}-3`,
        name: '氢氧化铝+碳酸氢钠+颠茄',
        genericName: '斯达舒',
        icon: 'otc',
        brief: '中和胃酸并缓解胃肠道平滑肌痉挛',
        categoryId,
        isCommon: false,
        warnings: ['青光眼患者禁用', '前列腺肥大患者禁用']
      },
      {
        id: `drug-${categoryId}-4`,
        name: '氢氧化铝+三硅酸镁+颠茄',
        genericName: '胃舒平',
        icon: 'otc',
        brief: '中和胃酸、吸附胃蛋白酶并缓解胃肠道痉挛',
        categoryId,
        isCommon: false,
        warnings: ['青光眼患者禁用', '长期使用可能导致便秘']
      },
      {
        id: `drug-${categoryId}-5`,
        name: '铝碳酸镁',
        genericName: '铝碳酸镁',
        icon: 'otc',
        brief: '快速中和胃酸，同时吸附胆汁酸，保护胃黏膜',
        categoryId,
        isCommon: true,
        warnings: ['严重肾功能不全患者禁用']
      },
      {id: `drug-${categoryId}-6`,name: '碳酸钙兰达',
        genericName: '碳酸钙',
        icon: 'otc',
        brief: '快速中和胃酸，缓解胃酸过多症状',
        categoryId,
        isCommon: true,
        warnings: ['高钙血症患者禁用', '长期使用可能导致高钙血症']
      },
      {
        id: `drug-${categoryId}-7`,
        name: '碳酸钙+氢氧化铝+三硅酸镁',
        genericName: '复方抗酸药',
        icon: 'otc',
        brief: '多重作用机制，快速中和胃酸并保护胃黏膜',
        categoryId,
        isCommon: false,
        warnings: ['肾功能不全患者慎用', '高钙血症患者禁用']
      },
      {
        id: `drug-${categoryId}-8`,
        name: '碳酸钙+二甲硅油',
        genericName: '复方抗酸消泡药',
        icon: 'otc',
        brief: '中和胃酸并消除胃肠道泡沫，缓解腹胀',
        categoryId,
        isCommon: false,
        warnings: ['高钙血症患者禁用']
      },
      {
        id: `drug-${categoryId}-9`,
        name: '碳酸钙甘氨酸',
        genericName: '碳酸钙甘氨酸复合物',
        icon: 'rx',
        brief: '快速中和胃酸，甘氨酸成分有助于胃黏膜修复',
        categoryId,
        isCommon: false,
        warnings: ['高钙血症患者禁用', '严重肾功能不全患者慎用']
      },
      {
        id: `drug-${categoryId}-10`,
        name: '铝镁加安达',
        genericName: '铝镁加复方制剂',
        icon: 'rx',
        brief: '中和胃酸，保护胃黏膜，缓解胃部不适',
        categoryId,
        isCommon: false,
        warnings: ['肾功能不全患者慎用']
      },
      {
        id: `drug-${categoryId}-11`,
        name: '碱式硝酸铋+碳酸氢钠+碳酸镁',
        genericName: '复方铋剂抗酸药',
        icon: 'otc',
        brief: '中和胃酸，保护胃黏膜，并有轻微抗菌作用',
        categoryId,
        isCommon: false,
        warnings: ['肾功能不全患者禁用', '长期使用可能导致铋中毒']
      }
    ];
  } else if (categoryId === 'h2-receptor-antagonist') {
    // H2受体阻断药类别，返回指定的7种药品
    mockDrugs = [
      {
        id: `drug-${categoryId}-1`,
        name: '西咪替丁',
        genericName: '西咪替丁',
        icon: 'rx',
        brief: '第一代H2受体阻断药，用于治疗胃酸过多相关疾病',
        categoryId,
        isCommon: true,
        warnings: ['肾功能不全患者需减量', '可能引起男性乳房发育']
      },
      {
        id: `drug-${categoryId}-2`,
        name: '雷尼替丁',
        genericName: '雷尼替丁',
        icon: 'rx',
        brief: '第二代H2受体阻断药，抑酸作用强于西咪替丁',
        categoryId,
        isCommon: true,
        warnings: ['严重肾功能不全患者慎用', '长期使用需监测肝功能']
      },
      {
        id: `drug-${categoryId}-3`,
        name: '枸橼酸铋雷尼替丁',
        genericName: '枸橼酸铋雷尼替丁',
        icon: 'rx',
        brief: '复方制剂，兼具H2受体阻断和胃黏膜保护作用',
        categoryId,
        isCommon: false,
        warnings: ['肾功能不全患者禁用', '长期使用可能导致铋中毒']
      },
      {
        id: `drug-${categoryId}-4`,
        name: '法莫替丁',
        genericName: '法莫替丁',
        icon: 'rx',
        brief: '第三代H2受体阻断药，作用强且副作用小',
        categoryId,
        isCommon: true,
        warnings: ['肾功能不全患者需减量', '孕妇及哺乳期妇女慎用']
      },
      {
        id: `drug-${categoryId}-5`,
        name: '尼扎替丁',
        genericName: '尼扎替丁',
        icon: 'rx',
        brief: '长效H2受体阻断药，每日一次给药',
        categoryId,
        isCommon: false,
        warnings: ['严重肾功能不全患者需减量', '可能引起头痛和头晕']
      },
      {
        id: `drug-${categoryId}-6`,
        name: '罗沙替丁',
        genericName: '罗沙替丁',
        icon: 'rx',
        brief: '强效H2受体阻断药，抑酸作用持久',
        categoryId,
        isCommon: false,
        warnings: ['肾功能不全患者需减量', '可能引起胃肠道不适']
      },
      {
        id: `drug-${categoryId}-7`,
        name: '拉呋替丁',
        genericName: '拉呋替丁',
        icon: 'rx',
        brief: '新型H2受体阻断药，抑酸作用强且选择性高',
        categoryId,
        isCommon: false,
        warnings: ['肾功能不全患者需减量', '可能引起肝功能异常']
      }
    ];
  } else if (categoryId === 'prostaglandin') {
    // 前列腺素药类别，返回指定的1种药品
    mockDrugs = [
      {
        id: `drug-${categoryId}-1`,
        name: '米索前列醇',
        genericName: '米索前列醇',
        icon: 'rx',
        brief: '合成前列腺素E1衍生物，用于预防胃溃疡和治疗胃酸过多',
        categoryId,
        isCommon: true,
        warnings: ['孕妇禁用', '可能引起腹泻和腹痛', '心血管疾病患者慎用']
      }
    ];
  } else if (categoryId === 'gastrointestinal-antispasmodic') {
    // 胃肠解痉药类别，返回指定的10种药品
    mockDrugs = [
      {
        id: `drug-${categoryId}-1`,
        name: '丁溴东莨菪碱',
        genericName: '丁溴东莨菪碱',
        icon: 'rx',
        brief: 'M胆碱受体阻断药，用于胃肠道痉挛和胆道痉挛',
        categoryId,
        isCommon: true,
        warnings: ['青光眼患者禁用', '前列腺肥大患者禁用', '可能引起口干和视力模糊']
      },
      {
        id: `drug-${categoryId}-2`,
        name: '甲溴贝那替嗪+奥加贝那替嗪',
        genericName: '复方贝那替嗪',
        icon: 'rx',
        brief: '复方解痉药，用于胃肠道功能紊乱和痉挛性疼痛',
        categoryId,
        isCommon: true,
        warnings: ['青光眼患者禁用', '严重心脏病患者慎用']
      },
      {
        id: `drug-${categoryId}-3`,
        name: '溴丙胺太林',
        genericName: '溴丙胺太林',
        icon: 'rx',
        brief: '季铵类解痉药，用于胃肠道和胆道痉挛',
        categoryId,
        isCommon: true,
        warnings: ['青光眼患者禁用', '机械性肠梗阻患者禁用']
      },
      {
        id: `drug-${categoryId}-4`,
        name: '枸橼酸阿尔维林',
        genericName: '枸橼酸阿尔维林',
        icon: 'rx',
        brief: '平滑肌松弛剂，用于胃肠道和胆道功能紊乱',
        categoryId,
        isCommon: true,
        warnings: ['对本品过敏者禁用', '孕妇及哺乳期妇女慎用']
      },
      {
        id: `drug-${categoryId}-5`,
        name: '复方枸橼酸阿尔维林',
        genericName: '复方枸橼酸阿尔维林',
        icon: 'rx',
        brief: '复方解痉药，用于胃肠道痉挛和功能紊乱',
        categoryId,
        isCommon: true,
        warnings: ['对本品过敏者禁用', '严重肝功能不全患者慎用']
      },
      {
        id: `drug-${categoryId}-6`,
        name: '曲美布汀',
        genericName: '曲美布汀',
        icon: 'rx',
        brief: '胃肠道调节剂，对胃肠道平滑肌有双向调节作用',
        categoryId,
        isCommon: true,
        warnings: ['对本品过敏者禁用', '可能引起皮疹和胃肠道不适']
      },
      {
        id: `drug-${categoryId}-7`,
        name: '匹维溴铵',
        genericName: '匹维溴铵',
        icon: 'rx',
        brief: '钙通道阻滞剂，用于肠易激综合征和肠道痉挛',
        categoryId,
        isCommon: true,
        warnings: ['对本品过敏者禁用', '孕妇及哺乳期妇女慎用']
      },
      {
        id: `drug-${categoryId}-8`,
        name: '奥替溴铵',
        genericName: '奥替溴铵',
        icon: 'rx',
        brief: '解痉药，用于胃肠道功能紊乱和痉挛性疼痛',
        categoryId,
        isCommon: true,
        warnings: ['青光眼患者禁用', '前列腺肥大患者禁用']
      },
      {
        id: `drug-${categoryId}-9`,
        name: '奥芬溴铵',
        genericName: '奥芬溴铵',
        icon: 'rx',
        brief: '抗胆碱药，用于胃肠道和胆道痉挛',
        categoryId,
        isCommon: true,
        warnings: ['青光眼患者禁用', '机械性肠梗阻患者禁用']
      },
      {
        id: `drug-${categoryId}-10`,
        name: '屈他维林',
        genericName: '屈他维林',
        icon: 'rx',
        brief: '平滑肌松弛剂，用于胃肠道、胆道和泌尿道痉挛',
        categoryId,
        isCommon: true,
        warnings: ['严重肝功能不全患者禁用', '可能引起心悸和头晕']
      }
    ];
  } else if (categoryId === 'digestive-aid') {
    // 助消化药类别，返回指定的6种药品
    mockDrugs = [
      {
        id: `drug-${categoryId}-1`,
        name: '胃蛋白酶',
        genericName: '胃蛋白酶',
        icon: 'rx',
        brief: '消化酶类药物，用于蛋白质消化不良，帮助分解食物中的蛋白质',
        categoryId,
        isCommon: true,
        warnings: ['对本品过敏者禁用', '不宜与酸性药物同服']
      },
      {
        id: `drug-${categoryId}-2`,
        name: '稀盐酸',
        genericName: '稀盐酸',
        icon: 'rx',
        brief: '用于胃酸缺乏引起的消化不良，帮助维持胃内酸性环境',
        categoryId,
        isCommon: true,
        warnings: ['胃溃疡患者禁用', '过量使用可能导致胃黏膜损伤']
      },
      {
        id: `drug-${categoryId}-3`,
        name: '多酶片',
        genericName: '多酶片',
        icon: 'otc',
        brief: '复合酶制剂，含有多种消化酶，用于各种消化不良症状',
        categoryId,
        isCommon: true,
        warnings: ['急性胰腺炎患者禁用', '对本品过敏者禁用']
      },
      {
        id: `drug-${categoryId}-4`,
        name: '胰酶',
        genericName: '胰酶',
        icon: 'rx',
        brief: '含有胰蛋白酶、胰淀粉酶和胰脂肪酶，用于胰腺外分泌功能不足',
        categoryId,
        isCommon: true,
        warnings: ['急性胰腺炎发作期禁用', '不可嚼碎服用']
      },
      {
        id: `drug-${categoryId}-5`,
        name: '米曲菌胰',
        genericName: '米曲菌胰酶片',
        icon: 'rx',
        brief: '复合酶制剂，含有米曲菌酶和胰酶，用于各种消化不良',
        categoryId,
        isCommon: true,
        warnings: ['急性胰腺炎患者禁用', '不可与热饮料同服']
      },
      {
        id: `drug-${categoryId}-6`,
        name: '干酵母',
        genericName: '干酵母',
        icon: 'otc',
        brief: '富含B族维生素和消化酶，用于食欲不振及消化不良',
        categoryId,
        isCommon: true,
        warnings: ['对本品过敏者禁用', '过量服用可能引起腹胀']
      }
    ];
  } else if (categoryId === 'prokinetic-antiemetic') {
    // 促肠胃动力药和止吐药催吐药类别，返回指定的4种药品
    mockDrugs = [
      {
        id: `drug-${categoryId}-1`,
        name: '甲氧氯普胺',
        genericName: '甲氧氯普胺',
        icon: 'rx',
        brief: '多巴胺D2受体拮抗剂，具有促胃肠动力和止吐作用，用于消化不良、恶心呕吐等症状',
        categoryId,
        isCommon: true,
        warnings: ['孕妇及哺乳期妇女慎用', '可能引起锥体外系反应', '帕金森病患者禁用']
      },
      {
        id: `drug-${categoryId}-2`,
        name: '多潘立酮',
        genericName: '多潘立酮',
        icon: 'rx',
        brief: '外周多巴胺D2受体拮抗剂，促进胃动力，用于消化不良、腹胀、恶心、呕吐',
        categoryId,
        isCommon: true,
        warnings: ['中重度肝功能不全患者慎用', '可能引起心律失常', '避免与酮康唑等药物合用']
      },
      {
        id: `drug-${categoryId}-3`,
        name: '莫沙必利',
        genericName: '莫沙必利',
        icon: 'rx',
        brief: '选择性5-HT4受体激动剂，促进胃肠蠕动，用于功能性消化不良、胃食管反流病',
        categoryId,
        isCommon: true,
        warnings: ['对本品过敏者禁用', '可能引起腹泻和腹痛', '孕妇及哺乳期妇女慎用']
      },
      {
        id: `drug-${categoryId}-4`,
        name: '伊托必利',
        genericName: '伊托必利',
        icon: 'rx',
        brief: '多巴胺D2受体拮抗剂和胆碱酯酶抑制剂，增强胃肠动力，用于消化不良、胃轻瘫等',
        categoryId,
        isCommon: true,
        warnings: ['对本品过敏者禁用', '可能引起腹痛和腹泻', '儿童、孕妇及哺乳期妇女慎用']
      }
    ];
  } else if (categoryId === 'antidiarrheal-laxative') {
    // 止泻药与泻药类别，返回指定的12种药品
    mockDrugs = [
      {
        id: `drug-${categoryId}-1`,
        name: '硫酸镁',
        genericName: '硫酸镁',
        icon: 'rx',
        brief: '渗透性泻药，用于便秘、肠梗阻和胆囊疾病的辅助治疗',
        categoryId,
        isCommon: true,
        warnings: ['肾功能不全患者慎用', '高镁血症患者禁用', '孕妇慎用']
      },
      {
        id: `drug-${categoryId}-2`,name: '硫酸镁+硫酸钠+硫酸钾',genericName: '硫酸镁复合制剂',icon: 'rx',brief: '复方泻药，用于肠道准备和便秘治疗',
        categoryId,
        isCommon: true,
        warnings: ['肾功能不全患者慎用', '电解质紊乱患者禁用']
      },
      {
        id: `drug-${categoryId}-3`,
        name: '比沙可啶',
        genericName: '比沙可啶',
        icon: 'rx',
        brief: '刺激性泻药，用于便秘和肠道准备',
        categoryId,
        isCommon: true,
        warnings: ['腹痛患者禁用', '孕妇及哺乳期妇女慎用', '长期使用可能导致依赖']
      },
      {
        id: `drug-${categoryId}-4`,
        name: '聚卡波非钙',
        genericName: '聚卡波非钙',
        icon: 'rx',
        brief: '容积性泻药，用于便秘和肠易激综合征',
        categoryId,
        isCommon: true,
        warnings: ['肠梗阻患者禁用', '可能引起腹胀', '需充足水分']
      },
      {
        id: `drug-${categoryId}-5`,
        name: '利那洛肽',
        genericName: '利那洛肽',
        icon: 'rx',
        brief: '鸟苷酸环化酶-C激动剂，用于便秘型肠易激综合征',
        categoryId,
        isCommon: true,
        warnings: ['儿童禁用', '可能引起腹泻', '孕妇及哺乳期妇女慎用']
      },
      {
        id: `drug-${categoryId}-6`,
        name: '聚乙二醇',
        genericName: '聚乙二醇',
        icon: 'rx',
        brief: '渗透性泻药，用于便秘和肠道准备',
        categoryId,
        isCommon: true,
        warnings: ['肠梗阻患者禁用', '可能引起腹胀和腹痛', '需充足水分']
      },
      {
        id: `drug-${categoryId}-7`,
        name: '多库酯钠',
        genericName: '多库酯钠',
        icon: 'rx',
        brief: '粪便软化剂，用于便秘和排便困难',
        categoryId,
        isCommon: true,
        warnings: ['腹痛患者禁用', '长期使用可能导致电解质紊乱']
      },
      {
        id: `drug-${categoryId}-8`,
        name: '甘油',
        genericName: '甘油',
        icon: 'rx',
        brief: '润滑性泻药，用于便秘和直肠排便困难',
        categoryId,
        isCommon: true,
        warnings: ['直肠炎患者禁用', '长期使用可能导致依赖']
      },
      {
        id: `drug-${categoryId}-9`,
        name: '液状石蜡',
        genericName: '液状石蜡',
        icon: 'rx',
        brief: '矿物油类泻药，用于便秘和肠道准备',
        categoryId,
        isCommon: true,
        warnings: ['可能影响脂溶性维生素吸收', '长期使用可能导致依赖', '误吸风险']
      },
      {
        id: `drug-${categoryId}-10`,
        name: '地芬诺酯',
        genericName: '地芬诺酯',
        icon: 'rx',
        brief: '阿片类止泻药，用于急慢性腹泻',
        categoryId,
        isCommon: true,
        warnings: ['肝病患者慎用', '可能引起依赖', '儿童禁用']
      },
      {
        id: `drug-${categoryId}-11`,
        name: '蒙脱石',
        genericName: '蒙脱石',
        icon: 'otc',
        brief: '吸附性止泻药，用于急慢性腹泻和肠炎',
        categoryId,
        isCommon: true,
        warnings: ['可能引起便秘', '需与其他药物间隔服用', '肠梗阻患者禁用']
      },
      {
        id: `drug-${categoryId}-12`,
        name: '消旋卡多曲',
        genericName: '消旋卡多曲',
        icon: 'rx',
        brief: '脑啡肽酶抑制剂，用于急性腹泻',
        categoryId,
        isCommon: true,
        warnings: ['对本品过敏者禁用', '可能引起便秘', '儿童慎用']
      }
    ];
  } else if (categoryId === 'intestinal-microecology') {
    // 肠道微生态药类别，返回指定的9种药品
    mockDrugs = [
      {
        id: `drug-${categoryId}-1`,
        name: '乳酶生',
        genericName: '乳酶生',
        icon: 'otc',
        brief: '活乳酸菌制剂，用于消化不良、肠道菌群失调引起的腹泻',
        categoryId,
        isCommon: true,
        warnings: ['热水中易失活', '不宜与抗菌药物同服', '儿童需减量使用']
      },
      {
        id: `drug-${categoryId}-2`,
        name: '地衣芽孢杆菌活菌',
        genericName: '地衣芽孢杆菌活菌',
        icon: 'rx',
        brief: '益生菌制剂，用于肠道菌群失调、急慢性腹泻',
        categoryId,
        isCommon: true,
        warnings: ['对本品过敏者禁用', '正在使用抗生素患者慎用', '需冷藏保存']
      },
      {
        id: `drug-${categoryId}-3`,
        name: '枯草杆菌、肠球菌二联活菌',
        genericName: '枯草杆菌、肠球菌二联活菌',
        icon: 'rx',
        brief: '复合益生菌制剂，用于肠道菌群失调、腹泻、便秘',
        categoryId,
        isCommon: true,
        warnings: ['对本品成分过敏者禁用', '正在使用抗生素患者慎用', '需冷藏保存']
      },
      {
        id: `drug-${categoryId}-4`,
        name: '蜡样芽孢杆菌活菌',
        genericName: '蜡样芽孢杆菌活菌',
        icon: 'rx',
        brief: '益生菌制剂，用于肠道菌群失调、急慢性腹泻',
        categoryId,
        isCommon: true,
        warnings: ['对本品过敏者禁用', '正在使用抗生素患者慎用', '免疫功能低下者慎用']
      },
      {
        id: `drug-${categoryId}-5`,
        name: '双歧杆菌活菌',
        genericName: '双歧杆菌活菌',
        icon: 'rx',
        brief: '益生菌制剂，用于肠道菌群失调、腹泻、便秘',
        categoryId,
        isCommon: true,
        warnings: ['对本品过敏者禁用', '正在使用抗生素患者慎用', '需冷藏保存']
      },
      {
        id: `drug-${categoryId}-6`,
        name: '双岐杆菌乳杆菌三联活菌',
        genericName: '双岐杆菌乳杆菌三联活菌',
        icon: 'rx',
        brief: '三联益生菌制剂，用于肠道菌群失调、腹泻、便秘',
        categoryId,
        isCommon: true,
        warnings: ['对本品成分过敏者禁用', '正在使用抗生素患者慎用', '需冷藏保存']
      },
      {
        id: `drug-${categoryId}-7`,
        name: '双歧杆菌三联活菌',
        genericName: '双歧杆菌三联活菌',
        icon: 'rx',
        brief: '三联益生菌制剂，用于肠道菌群失调、腹泻、便秘',
        categoryId,
        isCommon: true,
        warnings: ['对本品成分过敏者禁用', '正在使用抗生素患者慎用', '需冷藏保存']
      },
      {
        id: `drug-${categoryId}-8`,
        name: '双岐杆菌四联活菌',
        genericName: '双岐杆菌四联活菌',
        icon: 'rx',
        brief: '四联益生菌制剂，用于肠道菌群失调、腹泻、便秘',
        categoryId,
        isCommon: true,
        warnings: ['对本品成分过敏者禁用', '正在使用抗生素患者慎用', '需冷藏保存']
      },
      {
        id: `drug-${categoryId}-9`,
        name: '乳酸菌素',
        genericName: '乳酸菌素',
        icon: 'otc',
        brief: '乳酸菌代谢产物，用于肠道菌群失调、消化不良',
        categoryId,
        isCommon: true,
        warnings: ['对本品过敏者禁用', '儿童需减量使用', '孕妇及哺乳期妇女慎用']
      }
    ];
  } else if (categoryId === 'hepaticencephalopathy') {
    // 治肝性脑疾病药类别，返回指定的5种药品
    mockDrugs = [
      {
        id: `drug-${categoryId}-1`,
        name: '拉克替醇',
        genericName: '拉克替醇',
        icon: 'rx',
        brief: '渗透性泻药，用于肝性脑病的预防和治疗，降低血氨水平',
        categoryId,
        isCommon: true,
        warnings: ['肠梗阻患者禁用', '肾功能不全患者慎用', '可能引起腹胀和腹泻']
      },
      {
        id: `drug-${categoryId}-2`,
        name: '乳果糖',
        genericName: '乳果糖',
        icon: 'rx',
        brief: '渗透性泻药，用于肝性脑病的预防和治疗，降低血氨水平',
        categoryId,
        isCommon: true,
        warnings: ['肠梗阻患者禁用', '糖尿病患者慎用', '可能引起腹胀和腹泻']
      },
      {
        id: `drug-${categoryId}-3`,
        name: '谷氨酸',
        genericName: '谷氨酸',
        icon: 'rx',
        brief: '降血氨药物，用于肝性脑病的辅助治疗，参与氨代谢',
        categoryId,
        isCommon: true,
        warnings: ['肾功能不全患者慎用', '高钾血症患者禁用', '可能引起电解质紊乱']
      },
      {
        id: `drug-${categoryId}-4`,
        name: '门冬氨酸钾镁',
        genericName: '门冬氨酸钾镁',
        icon: 'rx',
        brief: '电解质补充剂，用于肝性脑病的辅助治疗，改善肝功能',
        categoryId,
        isCommon: true,
        warnings: ['高钾血症患者禁用', '肾功能不全患者慎用', '可能引起心律失常']
      },
      {
        id: `drug-${categoryId}-5`,
        name: '联苯双酯',
        genericName: '联苯双酯',
        icon: 'rx',
        brief: '肝保护剂，用于慢性肝炎、肝硬化的辅助治疗',
        categoryId,
        isCommon: true,
        warnings: ['对本品过敏者禁用', '孕妇及哺乳期妇女慎用', '可能引起头晕和乏力']
      }
    ];
  } else if (categoryId === 'hepatitis-adjuvant') {
    // 治疗肝炎辅助药类别，返回指定的7种药品
    mockDrugs = [
      {
        id: `drug-${categoryId}-1`,
        name: '门冬氨酸钾镁',
        genericName: '门冬氨酸钾镁',
        icon: 'rx',
        brief: '电解质补充剂，用于肝炎的辅助治疗，改善肝功能和能量代谢',
        categoryId,
        isCommon: true,
        warnings: ['高钾血症患者禁用', '肾功能不全患者慎用', '可能引起心律失常']
      },
      {
        id: `drug-${categoryId}-2`,
        name: '谷胱甘肽',
        genericName: '谷胱甘肽',
        icon: 'rx',
        brief: '抗氧化剂，用于肝炎的辅助治疗，保护肝细胞膜',
        categoryId,
        isCommon: true,
        warnings: ['对本品过敏者禁用', '可能引起皮疹和瘙痒', '孕妇及哺乳期妇女慎用']
      },
      {
        id: `drug-${categoryId}-3`,
        name: '葡醛内酯',
        genericName: '葡醛内酯',
        icon: 'rx',
        brief: '肝保护剂，用于肝炎的辅助治疗，促进肝细胞修复',
        categoryId,
        isCommon: true,
        warnings: ['对本品过敏者禁用', '可能引起胃肠道不适', '儿童需减量使用']
      },
      {
        id: `drug-${categoryId}-4`,
        name: '多烯磷脂酰胆碱',
        genericName: '多烯磷脂酰胆碱',
        icon: 'rx',
        brief: '肝细胞膜保护剂，用于肝炎的辅助治疗，修复受损肝细胞膜',
        categoryId,
        isCommon: true,
        warnings: ['对本品过敏者禁用', '可能引起胃肠道不适', '孕妇及哺乳期妇女慎用']
      },
      {
        id: `drug-${categoryId}-5`,
        name: '原卟啉钠',
        genericName: '原卟啉钠',
        icon: 'rx',
        brief: '肝保护剂，用于肝炎的辅助治疗，改善肝功能',
        categoryId,
        isCommon: true,
        warnings: ['对本品过敏者禁用', '可能引起光敏反应', '儿童需减量使用']
      },
      {
        id: `drug-${categoryId}-6`,
        name: '硫普罗宁',
        genericName: '硫普罗宁',
        icon: 'rx',
        brief: '肝保护剂，用于肝炎的辅助治疗，改善肝功能和降低转氨酶',
        categoryId,
        isCommon: true,
        warnings: ['对本品过敏者禁用', '可能引起皮疹和发热', '孕妇及哺乳期妇女慎用']
      },
      {
        id: `drug-${categoryId}-7`,
        name: '马洛替酯',
        genericName: '马洛替酯',
        icon: 'rx',
        brief: '肝保护剂，用于肝炎的辅助治疗，改善肝功能和蛋白质代谢',
        categoryId,
        isCommon: true,
        warnings: ['对本品过敏者禁用', '可能引起胃肠道不适', '儿童及老年人需减量使用']
      }
    ];
  } else if (categoryId === 'choleretic') {
    // 利胆药类别，返回指定的9种药品
    mockDrugs = [
      {
        id: `drug-${categoryId}-1`,
        name: '羟甲香豆素',
        genericName: '羟甲香豆素',
        icon: 'rx',
        brief: '利胆药，用于胆囊炎和胆结石的辅助治疗，促进胆汁分泌',
        categoryId,
        isCommon: true,
        warnings: ['对本品过敏者禁用', '胆道梗阻患者禁用', '可能引起胃肠道不适']
      },
      {
        id: `drug-${categoryId}-2`,
        name: '羟甲烟胺',
        genericName: '羟甲烟胺',
        icon: 'rx',
        brief: '利胆药，用于胆汁分泌不足和胆道功能障碍的治疗',
        categoryId,
        isCommon: true,
        warnings: ['对本品过敏者禁用', '急性肝炎患者慎用', '可能引起恶心和呕吐']
      },
      {
        id: `drug-${categoryId}-3`,
        name: '熊去氧胆酸',
        genericName: '熊去氧胆酸',
        icon: 'rx',
        brief: '利胆药，用于胆固醇性胆结石和胆汁淤积性肝病治疗',
        categoryId,
        isCommon: true,
        warnings: ['急性胆囊炎患者禁用', '胆道完全梗阻患者禁用', '可能引起腹泻']
      },
      {
        id: `drug-${categoryId}-4`,
        name: '去氢胆酸',
        genericName: '去氢胆酸',
        icon: 'rx',
        brief: '利胆药，用于胆汁分泌不足和胆囊功能失调的治疗',
        categoryId,
        isCommon: true,
        warnings: ['对本品过敏者禁用', '肝功能不全患者慎用', '可能引起皮肤过敏反应']
      },
      {
        id: `drug-${categoryId}-5`,
        name: '牛磺酸',
        genericName: '牛磺酸',
        icon: 'rx',
        brief: '利胆药，用于胆汁分泌不足和肝功能不全的辅助治疗',
        categoryId,
        isCommon: true,
        warnings: ['对本品过敏者禁用', '孕妇及哺乳期妇女慎用', '可能引起胃肠道不适']
      },
      {
        id: `drug-${categoryId}-6`,
        name: '亮菌甲素',
        genericName: '亮菌甲素',
        icon: 'rx',
        brief: '利胆药，用于慢性胆囊炎和胆汁分泌不足的治疗',
        categoryId,
        isCommon: true,
        warnings: ['对本品过敏者禁用', '急性胆囊炎患者禁用', '可能引起头晕和乏力']
      },
      {
        id: `drug-${categoryId}-7`,
        name: '茴三硫',
        genericName: '茴三硫',
        icon: 'rx',
        brief: '利胆药，用于胆汁分泌不足和胆囊功能障碍的治疗',
        categoryId,
        isCommon: true,
        warnings: ['对本品过敏者禁用', '胆道梗阻患者禁用', '可能引起胃肠道不适']
      },
      {
        id: `drug-${categoryId}-8`,
        name: '曲匹布通',
        genericName: '曲匹布通',
        icon: 'rx',
        brief: '利胆解痉药，用于胆道功能障碍和胆绞痛的治疗',
        categoryId,
        isCommon: true,
        warnings: ['对本品过敏者禁用', '青光眼患者禁用', '可能引起口干和视力模糊']
      },
      {
        id: `drug-${categoryId}-9`,
        name: '非布丙醇',
        genericName: '非布丙醇',
        icon: 'rx',
        brief: '利胆药，用于慢性胆囊炎和胆汁分泌不足的治疗',
        categoryId,
        isCommon: true,
        warnings: ['对本品过敏者禁用', '严重肝功能不全患者禁用', '可能引起皮疹和瘙痒']
      }
    ];
  } else if (categoryId === 'other-ulcer') {
    // 其他抗消化性溃疡病药物类别，返回指定的2种药品
    mockDrugs = [
      {
        id: `drug-${categoryId}-1`,
        name: '哌仑西平',
        genericName: '哌仑西平',
        icon: 'rx',
        brief: '抗胆碱能药物，用于治疗消化性溃疡，减少胃酸分泌',
        categoryId,
        isCommon: true,
        warnings: ['青光眼患者禁用', '前列腺肥大患者禁用', '可能引起口干和视力模糊']
      },
      {
        id: `drug-${categoryId}-2`,
        name: '丙谷胺',
        genericName: '丙谷胺',
        icon: 'rx',
        brief: '胃泌素受体拮抗剂，用于治疗消化性溃疡和胃炎',
        categoryId,
        isCommon: true,
        warnings: ['肾功能不全患者需减量', '可能引起头晕和嗜睡']
      }
    ];
  } else if (categoryId === 'pancreatitis-therapy') {
    // 治疗胰腺炎药类别，返回指定的4种药品
    mockDrugs = [
      {
        id: `drug-${categoryId}-1`,
        name: '生长抑素',
        genericName: '生长抑素',
        icon: 'rx',
        brief: '抑制胰液和胰酶分泌，用于急性胰腺炎的治疗，减少胰腺自我消化',
        categoryId,
        isCommon: true,
        warnings: ['对本品过敏者禁用', '可能引起血糖升高', '孕妇及哺乳期妇女慎用']
      },
      {
        id: `drug-${categoryId}-2`,
        name: '乌司他丁',
        genericName: '乌司他丁',
        icon: 'rx',
        brief: '蛋白酶抑制剂，用于急性胰腺炎的治疗，抑制胰酶活性',
        categoryId,
        isCommon: true,
        warnings: ['对本品过敏者禁用', '可能引起过敏反应', '儿童用药需谨慎']
      },
      {
        id: `drug-${categoryId}-3`,
        name: '甲璜酸加贝酯',
        genericName: '甲璜酸加贝酯',
        icon: 'rx',
        brief: '胰酶抑制剂，用于急性胰腺炎的治疗，抑制胰蛋白酶活性',
        categoryId,
        isCommon: true,
        warnings: ['对本品过敏者禁用', '可能引起肝功能异常', '孕妇及哺乳期妇女慎用']
      },
      {
        id: `drug-${categoryId}-4`,
        name: '萘莫司他',
        genericName: '萘莫司他',
        icon: 'rx',
        brief: '广谱蛋白酶抑制剂，用于急性胰腺炎的治疗，抑制多种胰酶活性',
        categoryId,
        isCommon: true,
        warnings: ['对本品过敏者禁用', '可能引起出血倾向', '严重肝功能不全患者慎用']
      }
    ];
  } else if (categoryId === 'other-digestive') {
    // 其他消化系统药物类别，返回指定的5种药品
    mockDrugs = [
      {
        id: `drug-${categoryId}-1`,
        name: '奥曲肽',
        genericName: '奥曲肽',
        icon: 'rx',
        brief: '人工合成的生长抑素类似物，用于治疗食管静脉曲张出血、胰腺炎等疾病',
        categoryId,
        isCommon: true,
        warnings: ['对本品过敏者禁用', '可能引起胆石形成', '糖尿病患者需监测血糖']
      },
      {
        id: `drug-${categoryId}-2`,
        name: '特利加压素',
        genericName: '特利加压素',
        icon: 'rx',
        brief: '血管加压素衍生物，用于治疗食管静脉曲张出血和肝肾综合征',
        categoryId,
        isCommon: true,
        warnings: ['对本品过敏者禁用', '可能引起心血管不良反应', '严重冠心病患者慎用']
      },
      {
        id: `drug-${categoryId}-3`,
        name: '美沙拉嗪',
        genericName: '美沙拉嗪',
        icon: 'rx',
        brief: '5-氨基水杨酸衍生物，用于治疗溃疡性结肠炎和克罗恩病',
        categoryId,
        isCommon: true,
        warnings: ['对本品过敏者禁用', '可能引起肾功能损害', '孕妇及哺乳期妇女慎用']
      },
      {
        id: `drug-${categoryId}-4`,
        name: '奥沙拉嗪',
        genericName: '奥沙拉嗪',
        icon: 'rx',
        brief: '5-氨基水杨酸前体药物，在结肠释放活性成分治疗炎症性肠病',
        categoryId,
        isCommon: true,
        warnings: ['对本品过敏者禁用', '可能引起胃肠道不适', '肾功能不全患者需减量']
      },
      {
        id: `drug-${categoryId}-5`,
        name: '巴柳氮钠',
        genericName: '巴柳氮钠',
        icon: 'rx',
        brief: '5-氨基水杨酸前体药物，用于治疗轻中度溃疡性结肠炎',
        categoryId,
        isCommon: true,
        warnings: ['对本品过敏者禁用', '可能引起头痛和皮疹', '严重肝功能不全患者慎用']
      }
    ];
  } else if (categoryId === 'oral-preparation') {
    // 口腔制剂类别，返回指定的6种药品
    mockDrugs = [
      {
        id: `drug-${categoryId}-1`,
        name: '复方硼砂(含漱液)',
        genericName: '复方硼砂含漱液',
        icon: 'rx',
        brief: '口腔清洁消毒剂，用于口腔炎、咽喉炎等口腔疾病的辅助治疗',
        categoryId,
        isCommon: true,
        warnings: ['对本品过敏者禁用', '儿童需在成人监护下使用', '避免吞咽，仅供含漱用']
      },
      {
        id: `drug-${categoryId}-2`,
        name: '克霉唑',
        genericName: '克霉唑',
        icon: 'rx',
        brief: '广谱抗真菌药，用于口腔念珠菌感染的治疗',
        categoryId,
        isCommon: true,
        warnings: ['对本品过敏者禁用', '长期使用可能引起口腔黏膜刺激', '孕妇及哺乳期妇女慎用']
      },
      {
        id: `drug-${categoryId}-3`,
        name: '葡萄糖酸氯已定(含漱剂)',
        genericName: '葡萄糖酸氯已定含漱剂',
        icon: 'rx',
        brief: '口腔抗菌剂，用于预防和治疗口腔感染，保持口腔卫生',
        categoryId,
        isCommon: true,
        warnings: ['对本品过敏者禁用', '可能引起牙齿染色', '长期使用需医生指导']
      },
      {
        id: `drug-${categoryId}-4`,
        name: '醋酸氯己定',
        genericName: '醋酸氯己定',
        icon: 'rx',
        brief: '口腔消毒剂，用于口腔黏膜消毒和预防感染',
        categoryId,
        isCommon: true,
        warnings: ['对本品过敏者禁用', '可能引起味觉改变', '避免长期大面积使用']
      },
      {
        id: `drug-${categoryId}-5`,
        name: '浓替硝唑',
        genericName: '浓替硝唑',
        icon: 'rx',
        brief: '抗原虫和抗菌药，用于厌氧菌引起的口腔感染',
        categoryId,
        isCommon: true,
        warnings: ['对本品过敏者禁用', '可能引起恶心和金属味', '血液病患者慎用']
      },
      {
        id: `drug-${categoryId}-6`,
        name: '西吡氯铵',
        genericName: '西吡氯铵',
        icon: 'rx',
        brief: '阳离子表面活性剂，用于口腔清洁和预防牙菌斑形成',
        categoryId,
        isCommon: true,
        warnings: ['对本品过敏者禁用', '可能引起口腔黏膜刺激', '儿童使用需遵医嘱']
      }
    ];
  } else if (categoryId === 'intermediate-acting-insulin') {
    // 中效胰岛素及其类似物类别，返回指定的2种药品
    mockDrugs = [
      {
        id: `drug-${categoryId}-1`,
        name: '低精蛋白锌胰岛素（注射剂）',
        genericName: '低精蛋白锌胰岛素注射剂',
        icon: 'rx',
        brief: '通过添加鱼精蛋白和锌离子制成的中效胰岛素，作用时间持续12-18小时，通常每日注射1-2次。',
        categoryId,
        isCommon: true,
        warnings: ['低血糖风险', '注射部位反应', '需规律用药']
      },
      {
        id: `drug-${categoryId}-2`,
        name: '精蛋白生物合成人胰岛素（注射剂）',
        genericName: '精蛋白生物合成人胰岛素注射剂',
        icon: 'rx',
        brief: '通过基因重组技术生产的中效胰岛素，作用时间持续12-16小时，生物利用度高，免疫原性低。',
        categoryId,
        isCommon: true,
        warnings: ['低血糖风险', '注射部位反应', '需规律用药']
      }
    ];
  } else if (categoryId === 'short-acting-insulin') {
    // 短效胰岛素及其类似物类别，返回指定的3种药品
    mockDrugs = [
      {
        id: `drug-${categoryId}-1`,
        name: '胰岛素(注射剂)',
        genericName: '胰岛素注射剂',
        icon: 'rx',
        brief: '常规胰岛素制剂，通过皮下注射给药，快速降低血糖，主要用于控制餐后血糖高峰',
        categoryId,
        isCommon: true,
        warnings: ['低血糖风险', '注射部位可能出现脂肪萎缩', '需在餐前15-30分钟注射']
      },
      {
        id: `drug-${categoryId}-2`,
        name: '生物合成人胰岛素（注射剂）',
        genericName: '生物合成人胰岛素注射剂',
        icon: 'rx',
        brief: '通过基因重组技术生产的胰岛素，与人体天然胰岛素结构相同，免疫原性低',
        categoryId,
        isCommon: true,
        warnings: ['低血糖风险', '首次使用需监测过敏反应', '需在餐前15-30分钟注射']
      },
      {
        id: `drug-${categoryId}-3`,
        name: '短效胰岛素类似物（注射剂）',
        genericName: '短效胰岛素类似物注射剂',
        icon: 'rx',
        brief: '结构修饰的胰岛素类似物，起效更快，作用时间更短，更接近生理胰岛素分泌模式',
        categoryId,
        isCommon: true,
        warnings: ['低血糖风险', '注射后需立即进餐', '肾功能不全患者需调整剂量']
      }
    ];
  } else if (categoryId === 'premixed-insulin') {
    // 预混胰岛素及其类似物类别，返回指定的5种药品
    mockDrugs = [
      {
        id: `drug-${categoryId}-1`,
        name: '动物源预混胰岛素（注射剂）',
        genericName: '动物源预混胰岛素注射剂',
        icon: 'rx',
        brief: '从动物胰腺提取的短效与中效胰岛素按比例混合，用于控制基础和餐后血糖。',
        categoryId,
        isCommon: true,
        warnings: ['低血糖风险', '动物源产品可能引起过敏反应', '需规律用药']
      },
      {
        id: `drug-${categoryId}-2`,
        name: '普通胰岛素预混（注射剂）',
        genericName: '普通胰岛素预混注射剂',
        icon: 'rx',
        brief: '常规人胰岛素与中效胰岛素按比例混合，提供基础和餐后血糖双重控制。',
        categoryId,
        isCommon: true,
        warnings: ['低血糖风险', '注射部位反应', '需规律用药']
      },
      {
        id: `drug-${categoryId}-3`,
        name: '胰岛素类似物预混（注射剂）',
        genericName: '胰岛素类似物预混注射剂',
        icon: 'rx',
        brief: '速效与长效胰岛素类似物按比例混合，起效更快，作用时间更接近生理胰岛素分泌。',
        categoryId,
        isCommon: true,
        warnings: ['低血糖风险', '注射后需立即进餐', '需规律用药']
      },
      {
        id: `drug-${categoryId}-4`,
        name: '长效胰岛素类似物(注射剂)',
        genericName: '长效胰岛素类似物注射剂',
        icon: 'rx',
        brief: '通过结构修饰的长效胰岛素类似物，作用时间持续24小时以上，每日一次注射。',
        categoryId,
        isCommon: true,
        warnings: ['低血糖风险', '注射部位反应', '需固定时间用药']
      },
      {
        id: `drug-${categoryId}-5`,
        name: '特胰岛素注射液',
        genericName: '特胰岛素注射液',
        icon: 'rx',
        brief: '特殊配方的胰岛素制剂，针对特定患者群体设计，提供个体化血糖管理方案。',
        categoryId,
        isCommon: true,
        warnings: ['低血糖风险', '需遵医嘱使用', '特殊人群需调整剂量']
      }
    ];
  } else if (categoryId === 'biguanides') {
    // 双胍类药品类别，返回指定的药品
    mockDrugs = [
      {
        id: `drug-${categoryId}-1`,
        name: '二甲双胍(片剂,胶囊,缓释片,缓释胶囊)',
        genericName: '二甲双胍',
        icon: 'rx',
        brief: '双胍类口服降糖药，通过抑制肝糖原异生、减少肝脏葡萄糖输出以及增加外周组织对葡萄糖的摄取和利用来降低血糖，是2型糖尿病治疗的一线药物。',
        categoryId,
        isCommon: true,
        warnings: ['肾功能不全患者慎用', '可能引起乳酸酸中毒', '需定期监测肾功能']
      }
    ];
  } else if (categoryId === 'sulfonylureas') {
    // 磺酰脲类衍生物类别，返回指定的6种药品
    mockDrugs = [
      {
        id: `drug-${categoryId}-1`,
        name: '格列本脲(片剂，胶囊)',
        genericName: '格列本脲',
        icon: 'rx',
        brief: '第二代磺酰脲类口服降糖药，通过刺激胰岛β细胞释放胰岛素来降低血糖，作用时间长，每日一次给药。',
        categoryId,
        isCommon: true,
        warnings: ['低血糖风险', '肾功能不全患者慎用', '需规律饮食']
      },
      {
        id: `drug-${categoryId}-2`,
        name: '格列吡嗪(片剂,胶囊,控释片,缓释片,缓释胶囊)',
        genericName: '格列吡嗪',
        icon: 'rx',
        brief: '第二代磺酰脲类口服降糖药，作用迅速，持续时间短，可有效控制餐后血糖，有多种剂型可供选择。',
        categoryId,
        isCommon: true,
        warnings: ['低血糖风险', '肝功能不全患者慎用', '需规律饮食']
      },
      {
        id: `drug-${categoryId}-3`,
        name: '格列美脲(片剂，胶囊)',
        genericName: '格列美脲',
        icon: 'rx',
        brief: '第三代磺酰脲类口服降糖药，作用时间长，每日一次给药，对心血管系统影响较小。',
        categoryId,
        isCommon: true,
        warnings: ['低血糖风险', '老年患者需调整剂量', '需规律饮食']
      },
      {
        id: `drug-${categoryId}-4`,
        name: '格列喹酮(片剂，胶囊)',
        genericName: '格列喹酮',
        icon: 'rx',
        brief: '第二代磺酰脲类口服降糖药，主要在肝脏代谢，适用于肾功能轻度受损的2型糖尿病患者。',
        categoryId,
        isCommon: true,
        warnings: ['低血糖风险', '严重肝功能不全患者禁用', '需规律饮食']
      },
      {
        id: `drug-${categoryId}-5`,
        name: '格列齐特(片剂，胶囊，缓释片，缓释胶囊)',
        genericName: '格列齐特',
        icon: 'rx',
        brief: '第二代磺酰脲类口服降糖药，具有改善血液流变学特性的作用，适用于伴有心血管疾病的糖尿病患者。',
        categoryId,
        isCommon: true,
        warnings: ['低血糖风险', '严重肝肾功能不全患者慎用', '需规律饮食']
      },
      {
        id: `drug-${categoryId}-6`,
        name: '格列齐特缓释胶囊',
        genericName: '格列齐特缓释胶囊',
        icon: 'rx',
        brief: '格列齐特的缓释剂型，药物释放缓慢平稳，血药浓度波动小，每日一次给药，提高患者依从性。',
        categoryId,
        isCommon: true,
        warnings: ['低血糖风险', '严重肝肾功能不全患者慎用', '需规律饮食', '不可咀嚼或破碎服用']
      }
    ];
  } else if (categoryId === 'alpha-glucosidase-inhibitors') {
    // α-葡萄糖苷酶抑制剂类别，返回指定的3种药品
    mockDrugs = [
      {
        id: `drug-${categoryId}-1`,
        name: '阿卡波糖(片剂，胶囊)',
        genericName: '阿卡波糖',
        icon: 'rx',
        brief: 'α-葡萄糖苷酶抑制剂，通过延缓碳水化合物在肠道的吸收来降低餐后血糖，适用于2型糖尿病患者，尤其是以碳水化合物为主要食物的人群。',
        categoryId,
        isCommon: true,
        warnings: ['胃肠道反应如腹胀、腹泻', '严重肾功能不全患者禁用', '需与第一口食物同服']
      },
      {
        id: `drug-${categoryId}-2`,
        name: '伏格列波糖(片剂，胶囊)',
        genericName: '伏格列波糖',
        icon: 'rx',
        brief: 'α-葡萄糖苷酶抑制剂，选择性抑制蔗糖酶和麦芽糖酶，有效降低餐后血糖，胃肠道副作用较阿卡波糖小。',
        categoryId,
        isCommon: true,
        warnings: ['可能引起腹胀、排气增多', '严重胃肠道疾病患者慎用', '需与第一口食物同服']
      },
      {
        id: `drug-${categoryId}-3`,
        name: '米格列醇(片剂)',
        genericName: '米格列醇',
        icon: 'rx',
        brief: 'α-葡萄糖苷酶抑制剂，结构与葡萄糖相似，通过竞争性抑制小肠刷状缘的α-葡萄糖苷酶，延缓碳水化合物吸收。',
        categoryId,
        isCommon: true,
        warnings: ['胃肠道反应如腹胀、腹泻', '严重肾功能不全患者禁用', '需与第一口食物同服', '不可嚼碎服用']
      }
    ];
  } else if (categoryId === 'thiazolidinediones') {
    // 噻唑啉二酮类药品类别，返回指定的2种药品
    mockDrugs = [
      {
        id: `drug-${categoryId}-1`,
        name: '吡格列酮(片剂，胶囊)',
        genericName: '吡格列酮',
        icon: 'rx',
        brief: '噻唑烷二酮类胰岛素增敏剂，通过激活过氧化物酶体增殖物激活受体γ(PPAR-γ)增强组织对胰岛素的敏感性，改善胰岛素抵抗。',
        categoryId,
        isCommon: true,
        warnings: ['可能引起体重增加', '心力衰竭患者禁用', '需定期监测肝功能', '骨折风险增加']
      },
      {
        id: `drug-${categoryId}-2`,
        name: '罗格列酮(片剂，胶囊)',
        genericName: '罗格列酮',
        icon: 'rx',
        brief: '噻唑烷二酮类胰岛素增敏剂，通过激活PPAR-γ受体增强组织对胰岛素的敏感性，改善胰岛素抵抗，降糖效果显著。',
        categoryId,
        isCommon: true,
        warnings: ['心血管风险增加', '心力衰竭患者禁用', '需定期监测肝功能', '可能引起水肿']
      }
    ];
  } else if (categoryId === 'dpp4-inhibitors') {
    // DPP-4抑制剂类别，返回指定的5种药品
    mockDrugs = [
      {
        id: `drug-${categoryId}-1`,
        name: '阿格列汀(片剂)',
        genericName: '阿格列汀',
        icon: 'rx',
        brief: 'DPP-4抑制剂，通过选择性抑制二肽基肽酶-4活性，增加体内肠促胰素水平，促进胰岛素分泌，降低血糖。',
        categoryId,
        isCommon: true,
        warnings: ['肾功能不全患者需调整剂量', '可能引起头痛和鼻咽炎', '孕妇及哺乳期妇女慎用']
      },
      {
        id: `drug-${categoryId}-2`,
        name: '利格列汀(片剂)',
        genericName: '利格列汀',
        icon: 'rx',
        brief: 'DPP-4抑制剂，通过抑制二肽基肽酶-4，增加体内肠促胰素水平，促进胰岛素分泌，降低血糖，主要经胆汁排泄。',
        categoryId,
        isCommon: true,
        warnings: ['可能引起胰腺炎', '关节痛风险增加', '肾功能不全患者无需调整剂量']
      },
      {
        id: `drug-${categoryId}-3`,
        name: '沙格列汀(片剂)',
        genericName: '沙格列汀',
        icon: 'rx',
        brief: 'DPP-4抑制剂，通过选择性抑制二肽基肽酶-4，增加体内肠促胰素水平，促进胰岛素分泌，降低血糖。',
        categoryId,
        isCommon: true,
        warnings: ['可能引起上呼吸道感染', '肾功能不全患者需调整剂量', '有胰腺炎病史患者慎用']
      },
      {
        id: `drug-${categoryId}-4`,
        name: '维格列汀(片剂)',
        genericName: '维格列汀',
        icon: 'rx',
        brief: 'DPP-4抑制剂，通过抑制二肽基肽酶-4，增加体内肠促胰素水平，促进胰岛素分泌，降低血糖，需每日两次给药。',
        categoryId,
        isCommon: true,
        warnings: ['可能引起肝功能异常', '肾功能不全患者需调整剂量', '需定期监测肝功能']
      },
      {
        id: `drug-${categoryId}-5`,
        name: '西格列汀(片剂)',
        genericName: '西格列汀',
        icon: 'rx',
        brief: 'DPP-4抑制剂，通过选择性抑制二肽基肽酶-4，增加体内肠促胰素水平，促进胰岛素分泌，降低血糖。',
        categoryId,
        isCommon: true,
        warnings: ['可能引起头痛和上呼吸道感染', '肾功能不全患者需调整剂量', '有胰腺炎病史患者慎用']
      }
    ];
  } else if (categoryId === 'vitamins') {
    // 维生素类药品
    mockDrugs = [
      {
        id: `drug-${categoryId}-1`,
        name: '维生素B1(注射剂,片剂)',
        genericName: '维生素B1',
        icon: 'otc',
        brief: '用于预防和治疗维生素B1缺乏症，如脚气病等',
        categoryId,
        isCommon: true,
        warnings: ['罕见过敏反应', '大剂量可能引起头痛、烦躁、心律失常等']
      },
      {
        id: `drug-${categoryId}-2`,
        name: '维生素B2(片剂,注射剂)',
        genericName: '维生素B2',
        icon: 'otc',
        brief: '用于预防和治疗维生素B2缺乏症，如口角炎、唇干裂、舌炎等',
        categoryId,
        isCommon: true,
        warnings: ['尿液可能呈黄色']
      },
      {
        id: `drug-${categoryId}-3`,
        name: '维生素B6(注射剂,片剂)',
        genericName: '维生素B6',
        icon: 'otc',
        brief: '用于预防和治疗维生素B6缺乏症，也可用于妊娠、放射病及抗癌药所致的呕吐等',
        categoryId,
        isCommon: true,
        warnings: ['长期大剂量使用可能导致周围神经炎']
      },
      {
        id: `drug-${categoryId}-4`,
        name: '维生素C(注射剂,片剂)',
        genericName: '维生素C',
        icon: 'otc',
        brief: '用于预防和治疗坏血病以及各种急、慢性传染性疾病等的辅助治疗',
        categoryId,
        isCommon: true,
        warnings: ['长期大剂量使用可能引起尿酸盐、半胱氨酸盐或草酸盐结石']
      },
      {
        id: `drug-${categoryId}-5`,
        name: '维生素D2(片剂，软胶囊，注射剂)',
        genericName: '维生素D2',
        icon: 'otc',
        brief: '用于维生素D缺乏症的预防与治疗，如慢性低钙血症、低磷血症、佝偻病等',
        categoryId,
        isCommon: true,
        warnings: ['长期大剂量使用可引起中毒，表现为高钙血症等']
      },
      {
        id: `drug-${categoryId}-6`,
        name: '维生素D3(注射剂)',
        genericName: '维生素D3',
        icon: 'rx',
        brief: '用于维生素D缺乏症的预防与治疗，如佝偻病、骨软化症等',
        categoryId,
        isCommon: true,
        warnings: ['高钙血症患者禁用']
      },
      {
        id: `drug-${categoryId}-7`,
        name: '阿法骨化醇(片剂，软胶囊，胶囊)',
        genericName: '阿法骨化醇',
        icon: 'rx',
        brief: '用于佝偻病和软骨病、肾性骨病、骨质疏松症等的治疗',
        categoryId,
        isCommon: true,
        warnings: ['对维生素D及其类似物过敏、有高钙血症、有维生素D中毒征象者禁用']
      },
      {
        id: `drug-${categoryId}-8`,
        name: '复合维生素B(片剂)',
        genericName: '复合维生素B',
        icon: 'otc',
        brief: '用于预防和治疗B族维生素缺乏所致的营养不良、厌食、脚气病、糙皮病等',
        categoryId,
        isCommon: true,
        warnings: ['大剂量服用可出现烦躁、疲倦、食欲减退等']
      },
      {
        id: `drug-${categoryId}-9`,
        name: '骨化三醇(软胶囊，注射剂)',
        genericName: '骨化三醇',
        icon: 'rx',
        brief: '用于绝经后骨质疏松、慢性肾功能衰竭尤其是接受血液透析病人的肾性骨营养不良症等',
        categoryId,
        isCommon: true,
        warnings: ['有维生素D中毒迹象的病人禁用']
      },
      {
        id: `drug-${categoryId}-10`,
        name: '水溶性维生素(注射剂)',
        genericName: '水溶性维生素',
        icon: 'rx',
        brief: '用于补充每日各种水溶性维生素的生理需要，使机体各有关生化反应能正常进行',
        categoryId,
        isCommon: true,
        warnings: ['对本品中任何一种成分过敏的患者禁用']
      },
      {
        id: `drug-${categoryId}-11`,
        name: '碳酸钙D3(片剂，颗粒剂)',
        genericName: '碳酸钙D3',
        icon: 'otc',
        brief: '用于儿童、妊娠和哺乳期妇女、更年期妇女、老年人等的钙补充剂，并帮助防治骨质疏松症',
        categoryId,
        isCommon: true,
        warnings: ['过量服用可发生高钙血症']
      },
      {
        id: `drug-${categoryId}-12`,
        name: '维生素A(软胶囊)',
        genericName: '维生素A',
        icon: 'rx',
        brief: '用于预防和治疗维生素A缺乏症，如夜盲症、干眼症、角膜软化、皮肤粗糙角化等',
        categoryId,
        isCommon: true,
        warnings: ['长期过量服用可引起慢性中毒']
      },
      {
        id: `drug-${categoryId}-13`,
        name: '硒酵母(片剂，胶囊)',
        genericName: '硒酵母',
        icon: 'rx',
        brief: '用于低硒的肿瘤、肝病、心脑血管疾病或其他低硒引起的疾病',
        categoryId,
        isCommon: true,
        warnings: ['长期过量服用可致肝损害及指甲变形、毛发脱落等']
      },
      {
        id: `drug-${categoryId}-14`,
        name: '小儿碳酸钙D3(颗粒剂)',
        genericName: '小儿碳酸钙D3',
        icon: 'otc',
        brief: '用于儿童钙补充，帮助生长发育，防治佝偻病等',
        categoryId,
        isCommon: true,
        warnings: ['高钙血症、高尿酸血症患者禁用']
      },
      {
        id: `drug-${categoryId}-15`,
        name: '烟酰胺(片剂，注射剂)',
        genericName: '烟酰胺',
        icon: 'rx',
        brief: '用于防治糙皮病等烟酸缺乏病',
        categoryId,
        isCommon: true,
        warnings: ['个别有头晕、恶心、上腹不适、食欲不振等']
      },
      {
        id: `drug-${categoryId}-16`,
        name: '脂溶性维生素I(II)(注射剂)',
        genericName: '脂溶性维生素I(II)',
        icon: 'rx',
        brief: '用于补充脂溶性维生素，适用于不能经口脂溶性维生素摄入的患者',
        categoryId,
        isCommon: true,
        warnings: ['对本品中任何一种成分过敏者禁用']
      }
    ];
  } else if (categoryId === 'minerals') {
    // 矿物质类药品
    mockDrugs = [
      {
        id: `drug-${categoryId}-1`,
        name: '氯化钾(片剂，缓释片，颗粒剂，注射液)',
        genericName: '氯化钾',
        icon: 'rx',
        brief: '用于治疗和预防低钾血症，以及洋地黄中毒引起的心律失常等',
        categoryId,
        isCommon: true,
        warnings: ['高钾血症患者禁用', '肾功能不全者慎用', '滴注速度不宜过快']
      },
      {
        id: `drug-${categoryId}-2`,
        name: '葡萄糖酸钙(片剂,注射剂,颗粒剂)',
        genericName: '葡萄糖酸钙',
        icon: 'otc',
        brief: '用于治疗钙缺乏、急性血钙过低、碱中毒及甲状旁腺功能低下所致的手足搐搦症等',
        categoryId,
        isCommon: true,
        warnings: ['应用强心苷期间禁用', '肾功能不全者慎用']
      },
      {
        id: `drug-${categoryId}-3`,
        name: '醋酸钙(片剂，胶囊)',
        genericName: '醋酸钙',
        icon: 'rx',
        brief: '用于预防和治疗钙缺乏症，如骨质疏松、手足抽搐症、骨发育不全、佝偻病等',
        categoryId,
        isCommon: true,
        warnings: ['心肾功能不全者慎用', '对本品过敏者禁用']
      },
      {
        id: `drug-${categoryId}-4`,
        name: '复合磷酸氢钾(注射剂)',
        genericName: '复合磷酸氢钾',
        icon: 'rx',
        brief: '用于完全胃肠外营养疗法中作为磷的补充剂',
        categoryId,
        isCommon: true,
        warnings: ['肾功能不全者禁用', '严禁直接注射']
      },
      {
        id: `drug-${categoryId}-5`,
        name: '枸橼酸钾(颗粒剂)',
        genericName: '枸橼酸钾',
        icon: 'rx',
        brief: '用于防治各种原因引起的低钾血症',
        categoryId,
        isCommon: true,
        warnings: ['高钾血症患者禁用', '严重肾功能不全者慎用']
      },
      {
        id: `drug-${categoryId}-6`,
        name: '硫酸锌(片剂，口服溶液剂，糖浆剂)',
        genericName: '硫酸锌',
        icon: 'otc',
        brief: '用于锌缺乏引起的食欲缺乏、异食癖等',
        categoryId,
        isCommon: true,
        warnings: ['消化道溃疡患者禁用', '应餐后服用']
      },
      {
        id: `drug-${categoryId}-7`,
        name: '氯化钙(注射剂)',
        genericName: '氯化钙',
        icon: 'rx',
        brief: '用于治疗钙缺乏、急性血钙过低等',
        categoryId,
        isCommon: true,
        warnings: ['注射速度过快可引起心律失常', '应用强心苷期间禁用']
      },
      {
        id: `drug-${categoryId}-8`,
        name: '门冬氨酸钾镁(片剂，注射剂)',
        genericName: '门冬氨酸钾镁',
        icon: 'rx',
        brief: '用于低钾血症、洋地黄中毒引起的心律失常等',
        categoryId,
        isCommon: true,
        warnings: ['高钾血症禁用', '房室传导阻滞者慎用']
      },
      {
        id: `drug-${categoryId}-9`,
        name: '碳酸钙(片剂，胶囊，颗粒剂)',
        genericName: '碳酸钙',
        icon: 'otc',
        brief: '用于预防和治疗钙缺乏症',
        categoryId,
        isCommon: true,
        warnings: ['高钙血症禁用', '心肾功能不全者慎用']
      }
    ];
  } else if (categoryId === 'other-oral-hypoglycemic') {
    // 其他口服降血糖药类别，返回指定的5种药品
    mockDrugs = [
      {
        id: `drug-${categoryId}-1`,
        name: '瑞格列奈(片剂)',
        genericName: '瑞格列奈',
        icon: 'rx',
        brief: '非磺脲类促胰岛素分泌剂，通过关闭胰岛β细胞膜上的ATP敏感性钾通道，刺激胰岛素释放，降低餐后血糖。',
        categoryId,
        isCommon: true,
        warnings: ['低血糖风险', '餐前服用效果更佳', '肾功能不全患者需调整剂量']
      },
      {
        id: `drug-${categoryId}-2`,
        name: '那格列奈(片剂，胶囊)',
        genericName: '那格列奈',
        icon: 'rx',
        brief: '非磺脲类促胰岛素分泌剂，通过刺激胰岛素快速释放，有效控制餐后血糖升高，作用时间短，低血糖风险较低。',
        categoryId,
        isCommon: true,
        warnings: ['餐前服用效果更佳', '可能引起轻度低血糖', '肝功能不全患者慎用']
      },
      {
        id: `drug-${categoryId}-3`,
        name: '米格列奈钙(片剂，胶囊)',
        genericName: '米格列奈钙',
        icon: 'rx',
        brief: '新型非磺脲类促胰岛素分泌剂，通过快速刺激胰岛素分泌，有效控制餐后血糖，作用迅速且短暂。',
        categoryId,
        isCommon: true,
        warnings: ['餐前立即服用', '低血糖风险', '严重肝肾功能不全患者禁用']
      },
      {
        id: `drug-${categoryId}-4`,
        name: '依帕司他(片剂，胶囊)',
        genericName: '依帕司他',
        icon: 'rx',
        brief: '醛糖还原酶抑制剂，通过抑制多元醇代谢通路，减少山梨醇在神经组织中的蓄积，改善糖尿病神经病变。',
        categoryId,
        isCommon: true,
        warnings: ['可能引起肝功能异常', '孕妇及哺乳期妇女慎用', '需定期监测肝功能']
      },
      {
        id: `drug-${categoryId}-5`,
        name: '硫辛酸(注射剂)',
        genericName: '硫辛酸',
        icon: 'rx',
        brief: '强效抗氧化剂，通过清除自由基，改善胰岛素敏感性，减轻氧化应激，用于糖尿病神经病变和辅助降糖治疗。',
        categoryId,
        isCommon: true,
        warnings: ['可能引起胃肠道不适', '注射部位可能出现疼痛', '甲状腺功能亢进患者慎用']
      }
    ];
  } else if (categoryId === 'antifibrinolytic') {
    // 抗纤维蛋白溶解药
    mockDrugs = [
      {
        id: `drug-${categoryId}-1`,
        name: '氨甲苯酸',
        genericName: '氨甲苯酸',
        icon: 'rx',
        brief: '抗纤维蛋白溶解药，用于止血治疗',
        categoryId,
        isCommon: false,
        warnings: []
      },
      {
        id: `drug-${categoryId}-2`,
        name: '氨甲环酸(片剂,胶囊,注射液,氯化钠注射液)',
        genericName: '氨甲环酸',
        icon: 'rx',
        brief: '抗纤维蛋白溶解药，适用于多种出血情况',
        categoryId,
        isCommon: false,
        warnings: []
      },
      {
        id: `drug-${categoryId}-3`,
        name: '氯化钠注射液',
        genericName: '氯化钠',
        icon: 'rx',
        brief: '电解质补充剂，用于各种原因导致的失水',
        categoryId,
        isCommon: false,
        warnings: []
      },
      {
        id: `drug-${categoryId}-4`,
        name: '氨基已酸(片剂，注射液，氯化钠注射波)',
        genericName: '氨基已酸',
        icon: 'rx',
        brief: '抗纤维蛋白溶解药，用于预防和治疗出血',
        categoryId,
        isCommon: false,
        warnings: []
      }
    ];
  } else if (categoryId === 'antithrombotic') {
    // 抗血栓形成药
    mockDrugs = [
      {
        id: `drug-${categoryId}-1`,
        name: '华法林(片剂)',
        genericName: '华法林',
        icon: 'rx',
        brief: '口服抗凝药，用于预防和治疗血栓栓塞性疾病',
        categoryId,
        isCommon: true,
        warnings: ['需定期监测INR值', '与多种药物有相互作用']
      },
      {
        id: `drug-${categoryId}-2`,
        name: '肝素(注射剂)',
        genericName: '肝素',
        icon: 'rx',
        brief: '注射用抗凝药，用于血栓栓塞性疾病、心肌梗死等',
        categoryId,
        isCommon: true,
        warnings: ['可能引起出血', '需监测APTT值']
      },
      {
        id: `drug-${categoryId}-3`,
        name: '达肝素钠(注射液)',
        genericName: '达肝素钠',
        icon: 'rx',
        brief: '低分子肝素，用于预防和治疗深静脉血栓等',
        categoryId,
        isCommon: true,
        warnings: ['出血风险', '肝肾功能不全者慎用']
      },
      {
        id: `drug-${categoryId}-4`,
        name: '低分子肝素(注射剂)',
        genericName: '低分子肝素',
        icon: 'rx',
        brief: '注射用抗凝药，用于预防和治疗血栓栓塞性疾病',
        categoryId,
        isCommon: true,
        warnings: ['可能引起出血', '肝肾功能不全者慎用']
      },
      {
        id: `drug-${categoryId}-5`,
        name: '那屈肝素钙(注射剂)',
        genericName: '那屈肝素钙',
        icon: 'rx',
        brief: '低分子肝素，用于预防和治疗深静脉血栓等',
        categoryId,
        isCommon: true,
        warnings: ['出血风险', '严重肝肾功能不全者禁用']
      },
      {
        id: `drug-${categoryId}-6`,
        name: '依诺肝素钠(注射剂)',
        genericName: '依诺肝素钠',
        icon: 'rx',
        brief: '低分子肝素，用于预防和治疗深静脉血栓等',
        categoryId,
        isCommon: true,
        warnings: ['出血风险', '肝肾功能不全者慎用']
      },
      {
        id: `drug-${categoryId}-7`,
        name: '阿司匹林(片剂,肠溶胶囊,缓释片,缓释胶囊)',
        genericName: '阿司匹林',
        icon: 'rx',
        brief: '抗血小板药，用于预防心脑血管疾病',
        categoryId,
        isCommon: true,
        warnings: ['胃肠道出血风险', '哮喘患者慎用']
      },
      {
        id: `drug-${categoryId}-8`,
        name: '双嘧达莫(片剂,注射剂)',
        genericName: '双嘧达莫',
        icon: 'rx',
        brief: '抗血小板药，用于预防血栓栓塞性疾病',
        categoryId,
        isCommon: true,
        warnings: ['可能引起头痛、头晕', '低血压患者慎用']
      },
      {
        id: `drug-${categoryId}-9`,
        name: '贝前列素(片剂)',
        genericName: '贝前列素',
        icon: 'rx',
        brief: '血管扩张药，用于改善慢性动脉闭塞性疾病',
        categoryId,
        isCommon: true,
        warnings: ['可能引起头痛、头晕', '妊娠或可能妊娠的妇女禁用']
      },
      {
        id: `drug-${categoryId}-10`,
        name: '氯吡格雷(片剂)',
        genericName: '氯吡格雷',
        icon: 'rx',
        brief: '抗血小板药，用于预防心脑血管疾病',
        categoryId,
        isCommon: true,
        warnings: ['出血风险', '需注意与其他药物的相互作用']
      },
      {
        id: `drug-${categoryId}-11`,
        name: '沙格雷酯(片剂)',
        genericName: '沙格雷酯',
        icon: 'rx',
        brief: '抗血小板药，用于改善慢性动脉闭塞性疾病',
        categoryId,
        isCommon: true,
        warnings: ['可能引起出血', '严重肝肾功能不全者禁用']
      },
      {
        id: `drug-${categoryId}-12`,
        name: '替罗非班(注射剂，氯化钠注射液)',
        genericName: '替罗非班',
        icon: 'rx',
        brief: '抗血小板药，用于急性冠脉综合征等',
        categoryId,
        isCommon: true,
        warnings: ['出血风险', '严重高血压患者慎用']
      },
      {
        id: `drug-${categoryId}-13`,
        name: '西洛他唑(片剂，胶囊)',
        genericName: '西洛他唑',
        icon: 'rx',
        brief: '抗血小板药，用于改善慢性动脉闭塞性疾病',
        categoryId,
        isCommon: true,
        warnings: ['可能引起头痛、心悸', '心力衰竭患者禁用']
      },
      {
        id: `drug-${categoryId}-14`,
        name: '依替巴肽(注射剂)',
        genericName: '依替巴肽',
        icon: 'rx',
        brief: '抗血小板药，用于急性冠脉综合征等',
        categoryId,
        isCommon: true,
        warnings: ['出血风险', '严重肾功能不全者慎用']
      },
      {
        id: `drug-${categoryId}-15`,
        name: '吲哚布芬(片剂)',
        genericName: '吲哚布芬',
        icon: 'rx',
        brief: '抗血小板药，用于预防心脑血管疾病',
        categoryId,
        isCommon: true,
        warnings: ['出血风险', '胃肠道疾病患者慎用']
      },
      {
        id: `drug-${categoryId}-16`,
        name: '尿激酶(注射剂)',
        genericName: '尿激酶',
        icon: 'rx',
        brief: '溶栓药，用于急性心肌梗死、肺栓塞等',
        categoryId,
        isCommon: true,
        warnings: ['出血风险高', '近期有出血史者禁用']
      },
      {
        id: `drug-${categoryId}-17`,
        name: '重组链激酶(注射剂)',
        genericName: '重组链激酶',
        icon: 'rx',
        brief: '溶栓药，用于急性心肌梗死等',
        categoryId,
        isCommon: true,
        warnings: ['出血风险', '过敏史者禁用']
      },
      {
        id: `drug-${categoryId}-18`,
        name: '阿替普酶(注射剂)',
        genericName: '阿替普酶',
        icon: 'rx',
        brief: '溶栓药，用于急性心肌梗死、脑梗死等',
        categoryId,
        isCommon: true,
        warnings: ['出血风险', '近期有手术史者禁用']
      },
      {
        id: `drug-${categoryId}-19`,
        name: '降纤酶(注射剂)',
        genericName: '降纤酶',
        icon: 'rx',
        brief: '降纤药，用于缺血性脑血管疾病等',
        categoryId,
        isCommon: true,
        warnings: ['出血风险', '严重肝肾功能不全者禁用']
      },
      {
        id: `drug-${categoryId}-20`,
        name: '纤溶酶(注射剂)',
        genericName: '纤溶酶',
        icon: 'rx',
        brief: '降纤药，用于缺血性脑血管疾病等',
        categoryId,
        isCommon: true,
        warnings: ['出血风险', '近期有出血史者禁用']
      },
      {
        id: `drug-${categoryId}-21`,
        name: '蚓激酶(肠溶片，肠溶胶囊)',
        genericName: '蚓激酶',
        icon: 'rx',
        brief: '抗血小板药，用于缺血性脑血管疾病等',
        categoryId,
        isCommon: true,
        warnings: ['出血风险', '有出血倾向者慎用']
      },
      {
        id: `drug-${categoryId}-22`,
        name: '阿加曲班',
        genericName: '阿加曲班',
        icon: 'rx',
        brief: '直接凝血酶抑制剂，用于缺血性脑血管疾病等',
        categoryId,
        isCommon: true,
        warnings: ['出血风险', '严重肝肾功能不全者慎用']
      },
      {
        id: `drug-${categoryId}-23`,
        name: '达比加群酯(胶囊)',
        genericName: '达比加群酯',
        icon: 'rx',
        brief: '直接凝血酶抑制剂，用于预防非瓣膜性房颤患者的卒中等',
        categoryId,
        isCommon: true,
        warnings: ['出血风险', '需注意与其他药物的相互作用']
      },
      {
        id: `drug-${categoryId}-24`,
        name: '磺达肝癸钠(注射剂)',
        genericName: '磺达肝癸钠',
        icon: 'rx',
        brief: '抗凝药，用于预防和治疗深静脉血栓等',
        categoryId,
        isCommon: true,
        warnings: ['出血风险', '严重肾功能不全者禁用']
      },
      {
        id: `drug-${categoryId}-25`,
        name: '利伐沙班(片剂)',
        genericName: '利伐沙班',
        icon: 'rx',
        brief: '口服抗凝药，用于预防和治疗血栓栓塞性疾病',
        categoryId,
        isCommon: true,
        warnings: ['出血风险', '需注意与其他药物的相互作用']
      },
      {
        id: `drug-${categoryId}-26`,
        name: '阿哌沙班(片剂)',
        genericName: '阿哌沙班',
        icon: 'rx',
        brief: '口服抗凝药，用于预防和治疗血栓栓塞性疾病',
        categoryId,
        isCommon: true,
        warnings: ['出血风险', '严重肝肾功能不全者慎用']
      },
      {
        id: `drug-${categoryId}-27`,
        name: '舒洛地特(软胶囊)',
        genericName: '舒洛地特',
        icon: 'rx',
        brief: '抗凝药，用于治疗血栓栓塞性疾病等',
        categoryId,
        isCommon: true,
        warnings: ['出血风险', '对肝素过敏者慎用']
      },
      {
        id: `drug-${categoryId}-28`,
        name: '阿魏酸哌嗪(片剂，胶囊)',
        genericName: '阿魏酸哌嗪',
        icon: 'rx',
        brief: '抗血小板药，用于治疗肾小球疾病等',
        categoryId,
        isCommon: true,
        warnings: ['对本品过敏者禁用', '妊娠及哺乳期妇女慎用']
      },
      {
        id: `drug-${categoryId}-29`,
        name: '奥扎格雷(注射剂)',
        genericName: '奥扎格雷',
        icon: 'rx',
        brief: '抗血小板药，用于急性血栓性脑梗死等',
        categoryId,
        isCommon: true,
        warnings: ['出血风险', '严重高血压患者禁用']
      }
    ];
  } else {
    // 其他类别保持原有逻辑
    mockDrugs = [
      {
        id: `drug-${categoryId}-1`,
        name: '阿莫西林胶囊',
        genericName: '阿莫西林',
        icon: 'rx',
        brief: '用于敏感菌所致的各种感染',
        categoryId,
        isCommon: true,
        warnings: ['对青霉素过敏者禁用']
      },
      {
        id: `drug-${categoryId}-2`,
        name: '布洛芬缓释胶囊',
        genericName: '布洛芬',
        icon: 'rx',
        brief: '用于缓解轻至中度疼痛',
        categoryId,
        isCommon: true,
        warnings: ['活动性消化道溃疡患者禁用']
      },
      {
        id: `drug-${categoryId}-3`,
        name: '盐酸雷尼替丁片',
        genericName: '雷尼替丁',
        icon: 'rx',
        brief: '用于缓解胃酸过多所致的胃痛、胃灼热感',
        categoryId,
        isCommon: true,
        warnings: ['严重肾功能不全患者慎用']
      },
      {
        id: `drug-${categoryId}-4`,
        name: '多潘立酮片',
        genericName: '多潘立酮',
        icon: 'rx',
        brief: '用于消化不良、腹胀、恶心、呕吐',
        categoryId,
        isCommon: true,
        warnings: ['中重度肝功能不全患者慎用']
      },
      {
        id: `drug-${categoryId}-5`,
        name: '维生素C片',
        genericName: '维生素C',
        icon: 'otc',
        brief: '用于预防和治疗维生素C缺乏症',
        categoryId,
        isCommon: false,
        warnings: []
      }
    ];
  }
  // 如果是维生素K和其他止血药类别，返回指定的19种药品
  if (categoryId === 'vitamin-k-hemostatic') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '甲萘氢醌(片剂)', genericName: '甲萘氢醌', icon: 'rx', brief: '用于维生素K缺乏症及低凝血酶原血症', categoryId, isCommon: true, warnings: ['肝功能不全患者慎用'] },
      { id: `drug-${categoryId}-2`, name: '凝血酶(外用冻干制剂)', genericName: '凝血酶', icon: 'rx', brief: '局部止血药，用于手术中不易结扎的小血管止血', categoryId, isCommon: true, warnings: ['严禁注射，必须外用'] },
      { id: `drug-${categoryId}-3`, name: '氯化钠注射液', genericName: '氯化钠', icon: 'rx', brief: '电解质补充药物，用于各种原因引起的失水', categoryId, isCommon: true, warnings: ['心功能不全患者慎用'] },
      { id: `drug-${categoryId}-4`, name: '人凝血因子(注射剂)', genericName: '人凝血因子', icon: 'rx', brief: '用于防治凝血因子缺乏引起的出血', categoryId, isCommon: false, warnings: ['有血栓形成倾向者慎用'] },
      { id: `drug-${categoryId}-5`, name: '重组人凝血因子四(注射剂)', genericName: '重组人凝血因子IV', icon: 'rx', brief: '用于治疗凝血因子IV缺乏症', categoryId, isCommon: false, warnings: ['过敏体质者慎用'] },
      { id: `drug-${categoryId}-6`, name: '维生素K1(片剂,注射剂)', genericName: '维生素K1', icon: 'rx', brief: '用于维生素K缺乏引起的出血', categoryId, isCommon: true, warnings: ['严重肝脏疾患或肝功能不良者禁用'] },
      { id: `drug-${categoryId}-7`, name: '亚硫酸氢钠甲萘醒', genericName: '亚硫酸氢钠甲萘醒', icon: 'rx', brief: '维生素K补充剂，用于维生素K缺乏症', categoryId, isCommon: false, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-8`, name: '酚磺乙胺(注射剂)', genericName: '酚磺乙胺', icon: 'rx', brief: '止血药，用于预防和治疗各种出血', categoryId, isCommon: true, warnings: ['过敏者禁用'] },
      { id: `drug-${categoryId}-9`, name: '巴曲酶(注射剂)', genericName: '巴曲酶', icon: 'rx', brief: '用于急性缺血性脑血管疾病', categoryId, isCommon: false, warnings: ['有出血史者禁用'] },
      { id: `drug-${categoryId}-10`, name: '白眉蛇毒血凝酶(注射剂)', genericName: '白眉蛇毒血凝酶', icon: 'rx', brief: '用于减少流血或止血', categoryId, isCommon: true, warnings: ['DIC及血液病所致的出血不宜使用'] },
      { id: `drug-${categoryId}-11`, name: '尖吻蝮蛇血凝酶(注射剂)', genericName: '尖吻蝮蛇血凝酶', icon: 'rx', brief: '用于各种出血性疾病', categoryId, isCommon: false, warnings: ['过敏者禁用'] },
      { id: `drug-${categoryId}-12`, name: '聚桂醇(注射剂)', genericName: '聚桂醇', icon: 'rx', brief: '用于治疗食管静脉曲张出血', categoryId, isCommon: false, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-13`, name: '卡络磺钠(片剂，注射剂，氯化钠注射)', genericName: '卡络磺钠', icon: 'rx', brief: '用于毛细血管通透性增加所致的出血', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-14`, name: '矛头蝮蛇血凝酶(注射剂)', genericName: '矛头蝮蛇血凝酶', icon: 'rx', brief: '用于各种出血的辅助治疗', categoryId, isCommon: false, warnings: ['有血栓病史者禁用'] },
      { id: `drug-${categoryId}-15`, name: '人凝血酶原复合物(注射剂)', genericName: '人凝血酶原复合物', icon: 'rx', brief: '用于治疗先天性和获得性凝血因子缺乏症', categoryId, isCommon: false, warnings: ['有血栓栓塞或弥散性血管内凝血史者禁用'] },
      { id: `drug-${categoryId}-16`, name: '人纤维蛋白原(注射剂)', genericName: '人纤维蛋白原', icon: 'rx', brief: '用于治疗产后大出血及因大手术、外伤或内出血等引起的纤维蛋白原缺乏而造成的凝血障碍', categoryId, isCommon: false, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-17`, name: '蛇毒血凝酶(注射剂)', genericName: '蛇毒血凝酶', icon: 'rx', brief: '用于各种出血的辅助治疗', categoryId, isCommon: false, warnings: ['有血栓病史者禁用'] },
      { id: `drug-${categoryId}-18`, name: '重组人凝血因子IX(注射剂)', genericName: '重组人凝血因子IX', icon: 'rx', brief: '用于治疗乙型血友病', categoryId, isCommon: false, warnings: ['过敏者禁用'] },
      { id: `drug-${categoryId}-19`, name: '重组人血小板生成素(注射剂)', genericName: '重组人血小板生成素', icon: 'rx', brief: '用于治疗实体瘤化疗后所致的血小板减少症', categoryId, isCommon: false, warnings: ['严重心脑血管疾病患者禁用'] }
    ];
  } else if (categoryId === 'iron-preparations') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '硫酸亚铁(片剂，缓释片）', genericName: '硫酸亚铁', icon: 'rx', brief: '用于预防和治疗缺铁性贫血', categoryId, isCommon: true, warnings: ['肝肾功能严重损害者禁用'] },
      { id: `drug-${categoryId}-2`, name: '右旋糖酐铁(注射剂)', genericName: '右旋糖酐铁', icon: 'rx', brief: '用于治疗缺铁性贫血，不能口服补铁的患者', categoryId, isCommon: false, warnings: ['严重肝肾功能损害者禁用'] },
      { id: `drug-${categoryId}-3`, name: '琥珀酸亚铁(片剂,缓释片,颗粒剂)', genericName: '琥珀酸亚铁', icon: 'rx', brief: '用于缺铁性贫血的预防和治疗', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '多糖铁复合物(胶囊)', genericName: '多糖铁复合物', icon: 'rx', brief: '用于治疗单纯性缺铁性贫血', categoryId, isCommon: true, warnings: ['血色素沉着症及含铁血黄素沉着症禁用'] },
      { id: `drug-${categoryId}-5`, name: '富马酸亚铁(片剂，胶囊，咀嚼片，颗粒剂，混悬溶液)', genericName: '富马酸亚铁', icon: 'rx', brief: '用于缺铁性贫血的治疗', categoryId, isCommon: true, warnings: ['肝肾功能严重损害者禁用'] },
      { id: `drug-${categoryId}-6`, name: '山梨醇铁(注射剂)', genericName: '山梨醇铁', icon: 'rx', brief: '用于治疗缺铁性贫血，口服铁剂无效或不能耐受的患者', categoryId, isCommon: false, warnings: ['严重肝肾功能损害者禁用'] }
    ];
  } else if (categoryId === 'vitamin-b12-folic-acid') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '维生素B12(注射液)', genericName: '维生素B12', icon: 'rx', brief: '用于治疗巨幼细胞性贫血，神经炎等', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '甲钴胺(片剂，胶囊，注射剂)', genericName: '甲钴胺', icon: 'rx', brief: '用于周围神经病', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '腺苷钴胺(片剂，注射剂)', genericName: '腺苷钴胺', icon: 'rx', brief: '用于巨幼细胞性贫血，营养不良性贫血等', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '利可君(片剂)', genericName: '利可君', icon: 'rx', brief: '用于预防和治疗白细胞减少症及血小板减少症', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '叶酸(片剂,注射液)', genericName: '叶酸', icon: 'rx', brief: '用于各种原因引起的叶酸缺乏及叶酸缺乏所致的巨幼细胞性贫血', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-6`, name: '重组人促红素(CHO细胞)(注射剂)', genericName: '重组人促红素(CHO细胞)', icon: 'rx', brief: '用于肾功能不全所致贫血', categoryId, isCommon: false, warnings: ['未控制的重度高血压患者禁用'] },
      { id: `drug-${categoryId}-7`, name: '重组人促红素(CHO细胞)', genericName: '重组人促红素(CHO细胞)', icon: 'rx', brief: '用于肾功能不全所致贫血', categoryId, isCommon: false, warnings: ['未控制的重度高血压患者禁用'] },
      { id: `drug-${categoryId}-8`, name: '重组人促红素-β(CHO细胞)(注射剂)', genericName: '重组人促红素-β(CHO细胞)', icon: 'rx', brief: '用于慢性肾衰竭患者的贫血治疗', categoryId, isCommon: false, warnings: ['未控制的重度高血压患者禁用'] }
    ];
  } else if (categoryId === 'blood-products') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '右旋糖酐(20、40、70)氯化钠/右旋糖酐(20、40、70)葡萄糖(注射剂）', genericName: '右旋糖酐', icon: 'rx', brief: '扩充血容量、改善微循环、抗血栓及保护器官功能等', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '琥珀酰明胶(注射剂)', genericName: '琥珀酰明胶', icon: 'rx', brief: '扩充血容量、改善微循环、维持血压及胶体渗透压。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '羟乙基淀粉(130/0.4)氯化钠(注射剂)', genericName: '羟乙基淀粉', icon: 'rx', brief: '可扩充血容量、改善微循环、维持血压及胶体渗透压，用于血容量不足、休克等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '人血白蛋白(注射剂)', genericName: '人血白蛋白', icon: 'rx', brief: '可维持血浆胶体渗透压、运输物质、营养支持，用于低蛋白血症、休克等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'parenteral-nutrition') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '复方氨基酸', genericName: '复方氨基酸', icon: 'rx', brief: '提供必需氨基酸，支持蛋白质合成与营养代谢，用于术后、肝病、烧伤等患者的营养支持。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '小儿复方氨基酸(18AA-I、18AA-I)(注射剂)', genericName: '小儿复方氨基酸', icon: 'rx', brief: '提供必需氨基酸，支持蛋白质合成与营养代谢，用于术后、肝病、烧伤等患者的营养支持。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '复方氨基酸(15AA)(注射剂)', genericName: '复方氨基酸', icon: 'rx', brief: '提供必需氨基酸，支持蛋白质合成与营养代谢，用于术后、肝病、烧伤等患者的营养支持。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '复方氨基酸(20AA)(注射剂)', genericName: '复方氨基酸', icon: 'rx', brief: '提供必需氨基酸，支持蛋白质合成与营养代谢，用于术后、肝病、烧伤等患者的营养支持。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '复方氨基酸(3AA)(注射剂)', genericName: '复方氨基酸', icon: 'rx', brief: '提供必需氨基酸，支持蛋白质合成与营养代谢，用于术后、肝病、烧伤等患者的营养支持。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-6`, name: '复方氨基酸(6AA)(注射剂)', genericName: '复方氨基酸', icon: 'rx', brief: '提供必需氨基酸，支持蛋白质合成与营养代谢，用于术后、肝病、烧伤等患者的营养支持。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-7`, name: '复方氨基酸(9AA)(注射剂)', genericName: '复方氨基酸', icon: 'rx', brief: '提供必需氨基酸，支持蛋白质合成与营养代谢，用于术后、肝病、烧伤等患者的营养支持。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-8`, name: '小儿复方氨基酸(19AA-I)(注射剂)', genericName: '小儿复方氨基酸', icon: 'rx', brief: '提供必需氨基酸，支持儿童生长发育及营养代谢，用于营养不足或疾病恢复期。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-9`, name: '脂肪乳(C14-24)(注射剂)', genericName: '脂肪乳', icon: 'rx', brief: '提供能量、构成细胞膜，参与激素合成及生理功能调节，是人体重要营养素。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-10`, name: '中/长链脂肪乳(C624)(注射剂)', genericName: '脂肪乳', icon: 'rx', brief: '提供能量、构成细胞膜，参与激素合成及生理功能调节，是人体重要营养素。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-11`, name: '脂肪乳氨基酸葡萄糖(注射剂)', genericName: '脂肪乳氨基酸葡萄糖', icon: 'rx', brief: '提供能量、氨基酸及葡萄糖，支持肠外营养，促进患者恢复。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'other-blood-substitute') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '精氨酸(注射剂)', genericName: '精氨酸', icon: 'rx', brief: '参与蛋白质合成、一氧化氮生成及尿素循环，支持免疫调节与伤口愈合，是重要氨基酸。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '甘油磷酸钠(注射剂)', genericName: '甘油磷酸钠', icon: 'rx', brief: '为静脉磷补充剂，参与骨形成、细胞膜组成及能量代谢，用于磷缺乏及静脉营养支持。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '糜蛋白酶(注射剂)', genericName: '糜蛋白酶', icon: 'rx', brief: '可分解蛋白质、稀释痰液，促进伤口愈合，用于呼吸道疾病及外科术后护理。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '胰蛋白酶(注射剂)', genericName: '胰蛋白酶', icon: 'rx', brief: '分解蛋白质、促进消化，用于胰腺功能不足、伤口处理及呼吸道疾病治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '腹膜透析液(注射剂)', genericName: '腹膜透析液', icon: 'rx', brief: '通过腹膜清除代谢废物、调节电解质及酸碱平衡，用于肾功能衰竭患者的替代治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-6`, name: '血液滤过置换基础液(注射剂)', genericName: '血液滤过置换基础液', icon: 'rx', brief: '补充体液，调节电解质及酸碱平衡，支持肾功能衰竭患者的血液净化治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-7`, name: '血液滤过置换液(注射剂)', genericName: '血液滤过置换液', icon: 'rx', brief: '补充体液，调节电解质及酸碱平衡，支持肾功能衰竭患者的血液净化治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'cardiotonic') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '地高辛(片剂,口服溶液,注射剂)', genericName: '地高辛', icon: 'rx', brief: '增强心肌收缩力、减慢心率，用于心力衰竭及心律失常（如房颤）治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '毒毛花苷K(注射剂)', genericName: '毒毛花苷K', icon: 'rx', brief: '增强心肌收缩力、减慢心率，用于急性心衰（尤其洋地黄无效）及房颤治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '去乙酰毛花苷(注射剂)', genericName: '去乙酰毛花苷', icon: 'rx', brief: '增强心肌收缩、减慢心率，用于急性心衰及快速型心律失常治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'other-cardiac-stimulant') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '多巴胺(注射剂)', genericName: '多巴胺', icon: 'rx', brief: '增强心肌收缩、扩张肾血管、升压，用于休克、心衰及低血压治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '多巴酚丁胺(注射剂)', genericName: '多巴酚丁胺', icon: 'rx', brief: '增强心肌收缩力，用于急性心衰、心源性休克及低心排综合征治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '间羟胺(注射剂)', genericName: '间羟胺', icon: 'rx', brief: '收缩血管、升压，用于低血压、休克及麻醉后血压维持。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '麻黄碱(注射剂)', genericName: '麻黄碱', icon: 'rx', brief: '收缩血管、升压、扩张支气管，用于低血压、休克及哮喘治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '去甲肾上腺素(注射剂)', genericName: '去甲肾上腺素', icon: 'rx', brief: '收缩血管、升压，用于低血压、休克及心脏骤停的急救治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-6`, name: '肾上腺素(注射剂)', genericName: '肾上腺素', icon: 'rx', brief: '强心、升压、扩支气管，用于休克、心脏骤停及过敏急救。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-7`, name: '异丙肾上腺素(注射剂)', genericName: '异丙肾上腺素', icon: 'rx', brief: '强心、扩支气管、升压，用于休克、哮喘及传导阻滞治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-8`, name: '去氧肾上腺素(注射剂)', genericName: '去氧肾上腺素', icon: 'rx', brief: '激动α受体收缩血管升压，用于低血压、休克、室上速及眼科散瞳。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-9`, name: '米多君(片剂)', genericName: '米多君', icon: 'rx', brief: '激动α1受体收缩血管升压，用于直立性低血压及压力性尿失禁治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-10`, name: '米力农(注射剂，氯化钠注射液，葡萄糖注射液) ', genericName: '米力农', icon: 'rx', brief: '增强心肌收缩、扩张血管，用于急性心衰及难治性心衰短期治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-11`, name: '左西孟旦(注射剂)', genericName: '左西孟旦', icon: 'rx', brief: '为钙增敏剂，增强心肌收缩、扩张血管，用于急性心衰（尤其传统治疗无效者）短期治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'vasodilator') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '硝酸甘油(片剂,注射剂,舌下片)', genericName: '硝酸甘油', icon: 'rx', brief: '扩张冠状动脉，缓解心绞痛，用于冠心病、心绞痛的治疗及预防。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '硝酸异山梨酯(片剂,缓释片,缓释胶囊,注射剂)', genericName: '硝酸异山梨酯', icon: 'rx', brief: '扩张冠状动脉，用于冠心病、心绞痛的治疗及预防，也用于慢性心衰。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '单硝酸异山梨酯(片剂，胶囊，缓释片，缓释胶囊，注射剂)', genericName: '单硝酸异山梨酯', icon: 'rx', brief: '长效硝酸酯类，扩张冠状动脉，用于冠心病、心绞痛的长期治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '尼可地尔(注射剂，片剂)', genericName: '尼可地尔', icon: 'rx', brief: '扩张冠状动脉，用于冠心病、心绞痛的治疗，尤其适用于微血管性心绞痛。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'other-cardiac-medications') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '丹参酮II A(注射剂)', genericName: '丹参酮', icon: 'rx', brief: '活血化瘀，改善心肌缺血，用于冠心病、心绞痛的辅助治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '葛根素(注射剂)', genericName: '葛根素', icon: 'rx', brief: '扩张冠脉血管，改善心肌供血，用于冠心病、心绞痛的辅助治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '果糖二磷酸钠(注射剂)', genericName: '果糖二磷酸钠', icon: 'rx', brief: '改善心肌代谢，用于冠心病、心肌梗死、心力衰竭等心肌缺血疾病。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '前列地尔(注射剂)', genericName: '前列地尔', icon: 'rx', brief: '扩张血管，抑制血小板聚集，用于慢性动脉闭塞症、心肌梗死等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '曲美他嗪(片剂，胶囊，缓释片)', genericName: '曲美他嗪', icon: 'rx', brief: '改善心肌能量代谢，用于冠心病、心绞痛的辅助治疗，减少发作频率。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-6`, name: '腺苷(注射剂)', genericName: '腺苷', icon: 'rx', brief: '用于阵发性室上性心动过速的诊断和治疗，也用于腺苷负荷试验。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-7`, name: '伊伐布雷定(片剂)', genericName: '伊伐布雷定', icon: 'rx', brief: '特异性减慢心率，用于心力衰竭、心绞痛的治疗，降低心血管事件风险。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'antiarrhythmic') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '胺碘酮(片剂，胶囊，注射剂)', genericName: '胺碘酮', icon: 'rx', brief: '1.危及生命的阵发室性心动过速及室颤的预防，也可用于其他药物无效的阵发性室上性心动过速、阵发心房扑动、心房颤动，包括合并预激综合征者及持续心房颤动、 心房扑动电转复后的维持治疗。2.可用于持续房颤、房扑时室率的控制。 ', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '奎尼丁(片剂)', genericName: '奎尼丁', icon: 'rx', brief: '心房颤动或心房扑动经电转复后的维持治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '利多卡因', genericName: '利多卡因', icon: 'rx', brief: '1.浸润麻醉、硬膜外麻醉、表面麻醉及神经传导阻滞。2.急性心肌梗死后室', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '美西律(片剂，胶囊)', genericName: '美西律', icon: 'rx', brief: '慢性室性心律失常，如室性期前收缩、室性心动过速。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '普鲁卡因胺', genericName: '普鲁卡因胺', icon: 'rx', brief: '危及生命的室性心律失常。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-6`, name: '普罗帕酮(片剂，胶囊，注射剂)', genericName: '普罗帕酮', icon: 'rx', brief: '阵发性室性心动过速、阵发性室上性心动过速及预激综合征伴室上性心动过速、 心房扑动或心房颤动的预防。也可用于各种期前收缩的治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-7`, name: '丙吡胺(片剂)', genericName: '丙吡胺', icon: 'rx', brief: '用于其他药物无效的危及生命的室性心律失常。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-8`, name: '莫雷西嗪(片剂)', genericName: '莫雷西嗪', icon: 'rx', brief: '用于室性心律失常，包括室性期前收缩及室性心动过速。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-9`, name: '伊布利特(注射剂)', genericName: '伊布利特', icon: 'rx', brief: '用于近期发作的房颤或房扑逆转成窦性心律。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'central-antiadrenergic') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '利血平(片剂,注射剂)', genericName: '利血平', icon: 'rx', brief: '高血压。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '地巴唑(片剂)', genericName: '地巴唑', icon: 'rx', brief: '1.轻度高血压、脑血管痉挛、胃肠平滑肌痉挛，脊髓灰质炎后遗症，外周颜面神经麻痹。2.妊娠后高血压综合征。3.青少年假性近视。 ', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '甲基多巴(片剂)', genericName: '甲基多巴', icon: 'rx', brief: '高血压。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '可乐定(片剂，贴剂，透皮贴剂)', genericName: '可乐定', icon: 'rx', brief: '1.高血压。2.高血压急症。3.偏头痛、绝经期潮热、痛经以及戒断阿片瘾毒。 4.用于各种青光眼。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'peripheral-antiadrenergic') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '哌唑嗪(片剂)', genericName: '哌唑嗪', icon: 'rx', brief: '轻、中度高血压。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '川芎嗪(注射剂)', genericName: '川芎嗪', icon: 'rx', brief: '闭塞性脑血管疾病。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '多沙唑嗪(片剂，胶囊，缓释片)', genericName: '多沙唑嗪', icon: 'rx', brief: '1.原发性轻、中度高血压。2.良性前列腺增生的对症治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '乌拉地尔(缓释片，缓释胶囊，注射剂)', genericName: '乌拉地尔', icon: 'rx', brief: '1.高血压危象，重度和极重度高血压以及难治性高血压。2.控制围手术期高血压。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'small-artery-smooth-muscle') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '硝普钠(注射剂)', genericName: '硝普钠', icon: 'rx', brief: '1.高血压急症，也可用于外科麻醉期间进行控制性降压。2.急性心力衰竭，亦用于急性心肌梗死或瓣膜关闭不全时的急性心力衰竭。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '肼屈嗪(片剂)', genericName: '肼屈嗪(片剂)', icon: 'rx', brief: '用于高血压和心力衰竭。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '复方利血平(片剂)', genericName: '复方利血平', icon: 'rx', brief: '1.浸润麻醉、硬膜外麻醉、表面麻醉及神经传导阻滞。2.急性心肌梗死后室', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '复方利血平氨苯蝶啶(片剂)', genericName: '复方利血平氨苯蝶啶', icon: 'rx', brief: '轻、中度高血压，对重度高血压需与其他降压药合用。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'diuretic') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '氢氯噻嗪(片剂)', genericName: '氢氯噻嗪', icon: 'rx', brief: '1.水肿性疾病。2.高血压。3.中枢性或肾性尿崩症。4.肾石症。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '吲达帕胺(片剂，胶囊，缓释片，缓释胶囊)', genericName: '吲达帕胺', icon: 'rx', brief: '高血压。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '呋塞米(片剂，注射剂)', genericName: '呋塞米', icon: 'rx', brief: '1.水肿性疾病。2.高血压。3.预防急性肾功能衰竭。4.高钾血症及高钙血症。 5.稀释性低钠血症。6.抗利尿激素分泌过多症。7.急性药物毒物中毒。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '布美他尼(片剂，注射剂)', genericName: '布美他尼', icon: 'rx', brief: '1.水肿性疾病。2.高血压。3.预防急性肾功能衰竭。4.高钾血症及高钙血症5.稀释性低钠血症。6.抗利尿激素分泌过多症。7.急性药物毒物中毒。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '托拉塞米(片剂，胶囊，注射剂)', genericName: '托拉塞米', icon: 'rx', brief: '1.充血性心力衰竭、肝硬化腹水、肾脏疾病所致的水肿。2.原发性高血压。 ', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-6`, name: '氨苯蝶啶(片剂)', genericName: '氨苯蝶啶', icon: 'rx', brief: '水肿性疾病。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-7`, name: '螺内酯(片剂，胶囊)', genericName: '螺内酯', icon: 'rx', brief: '1.水肿性疾病。2.高血压。3.原发性醛固酮增多症。4.低钾血症的预防。 ', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-8`, name: '阿米洛利(片剂)', genericName: '阿米洛利', icon: 'rx', brief: '水肿性疾病，亦可用于难治性低钾血症的辅助治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'peripheral-vasodilator') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '酚妥拉明(注射剂)', genericName: '酚妥拉明', icon: 'rx', brief: '1.诊断嗜铬细胞瘤及治疗其所致的高血压发作。2.治疗左心室衰竭。3.治疗去甲肾上腺素静脉给药外溢，用于防止皮肤坏死。4.勃起功能障碍的治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '阿魏酸钠(片剂)', genericName: '阿魏酸钠', icon: 'rx', brief: '动脉粥样硬化、冠心病、脑血管病、肾小球疾病、肺动脉高压、糖尿病性血管病变、脉管炎等血管性病症的辅助治疗以及白细胞和血小板减少，亦可用于偏头痛、血管性头痛的治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '二氢麦角碱(片剂，缓释片)', genericName: '二氢麦角碱', icon: 'rx', brief: '1.改善与老年化有关的精神退化的症状和体征。2.急慢性脑血管病后遗的功能、 智力减退的症状。3.轻中度血管性痴呆。4.血管性头痛。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '尼麦角林(片剂、胶囊)', genericName: '尼麦角林', icon: 'rx', brief: '扩张血管、改善脑循环，用于脑血管疾病、认知障碍及周围循环障碍治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '法舒地尔(注射剂)', genericName: '法舒地尔', icon: 'rx', brief: '改善和预防蛛网膜下隙出血术后的脑血管痉挛及引起的脑缺血症状。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-6`, name: '酚苄明(片剂，注射剂)', genericName: '酚苄明', icon: 'rx', brief: '1.嗜铬细胞瘤的治疗和术前准备。2.周围血管痉挛性疾病。3.前列腺增生引起的尿潴留。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-7`, name: '桂哌齐特(注射剂)', genericName: '桂哌齐特', icon: 'rx', brief: '1.脑血管疾病:脑动脉硬化，一过性脑缺血发作，脑血栓形成，脑栓塞、脑出血后遗症和脑外伤后遗症。2.心血管疾病:冠心病、心绞痛。3.外周血管疾病:下肢动脉粥样硬化病，血栓闭塞性脉管炎，动脉炎、雷诺病等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-8`, name: '己酮可可碱(片剂，缓释片，注射剂)', genericName: '阿米洛利', icon: 'rx', brief: '1.脑部血循环障碍如暂时性脑缺血发作、中风后遗症、脑缺血引起的脑功能碍；2.外周血循环障碍性疾病如慢性栓塞性脉管炎等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-9`, name: '烟酸(片剂，缓释片，注射剂)', genericName: '烟酸', icon: 'rx', brief: '1.预防和治疗烟酸缺乏症，如糙皮病等。2.缺血性心脏病。3.高胆固醇血症。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-10`, name: '肌醇姻酸酯(片剂)', genericName: '肌醇姻酸酯', icon: 'rx', brief: '1.高脂血症、动脉粥样硬化、各种末梢血管障碍性疾病的辅助治疗。2.预防和治疗冻疮。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-11`, name: '胰激肽原酶(肠溶片，注射剂)', genericName: '胰激肽原酶', icon: 'rx', brief: '微循环障碍性疾病，如糖尿病引起的肾病，周围神经病，视网膜病，眼底病及缺血性脑血管病，也可用于高血压病的辅助治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'vascular-protector') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '草木犀流浸液(片剂)', genericName: '草木犀流浸液', icon: 'rx', brief: '1.因创伤、外科手术等引起的软组织损伤肿胀。2.各期内痔、混合痔、炎性外痔、血栓性外痔等各种类型痔引起的出血、脱出、疼痛、肿胀、瘙痒等。3.痔手术后肿胀疼痛的治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '地奥司明(片剂)', genericName: '地奥司明', icon: 'rx', brief: '1.治疗静脉淋巴功能不全相关的各种症状。2.治疗急性痔发作有关的各种症状。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '复方角菜酸酯(乳膏剂，栓剂)', genericName: '复方角菜酸酯', icon: 'rx', brief: '1.痔疮及其他肛门疾病引起的疼痛、瘙痒、肿胀和出血进行对症治疗。2.缓解肛门局部手术后的不适。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '七叶皂苷(片剂，注射剂)', genericName: '七叶皂苷', icon: 'rx', brief: '1.脑水肿、创伤或手术所致肿胀，也用于静脉回流障碍性疾病。2.外用治疗急性闭合性的软组织损伤如肌腱、韧带、肌肉和关节部位的扭伤、压伤和瘀斑等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '曲克芦丁(片剂，胶囊剂，口服溶液剂，注射剂)', genericName: '曲克芦丁', icon: 'rx', brief: '闭塞综合征、血栓性静脉炎、毛细血管出血等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'non-selective-receptor-antagonist') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '普萘洛尔(片剂,缓释片,缓释胶囊,注射剂)', genericName: '普萘洛尔', icon: 'rx', brief: '1.作为二级预防，降低心肌梗死死亡率。2.高血压。3.劳力型心绞痛。4.控制室上性快速心律失常、室性心律失常，特别是与儿茶酚胺有关或洋地黄引起的心律失常。 5.减低肥厚性心肌病流出道压差，减轻心绞痛、心悸与昏厥等症状。6.配合a受体拮抗剂用于嗜铬细胞瘤病人控制心动过速。7.控制甲状腺功能亢进症的心率过快，也可用于治疗甲状腺危象。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '索他洛尔(片剂，注射剂)', genericName: '索他洛尔', icon: 'rx', brief: '1.转复，预防室上性心动过速，特别是房室结折返性心动过速，也可用于预激综合征伴室上性心动过速。2.心房扑动，心房颤动。3.各种室性心律失常，包括室性期前收缩，持续性及非持续性室性心动过速。4.急性心肌梗死并发严重心律失常。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'selective-receptor-antagonist') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '阿替洛尔(片剂)', genericName: '阿替洛尔', icon: 'rx', brief: '高血压、心绞痛、心肌梗死，也可用于心律失常、甲状腺功能亢进、嗜铬细胞瘤。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '比索洛尔(片剂，胶囊)', genericName: '比索洛尔', icon: 'rx', brief: '1.高血压、冠心病(心绞痛)。2.伴有心室收缩功能减退的中度至重度慢性稳定性心力衰竭。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '美托洛尔(片剂,胶囊,缓释片,注射剂)', genericName: '美托洛尔', icon: 'rx', brief: '高血压、心绞痛、心肌梗死、肥厚型心肌病、主动脉夹层、心律失常、甲状腺功能亢进、心脏神经官能症等，也用于心力衰竭的治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '艾司洛尔(注射剂) ', genericName: '艾司洛尔', icon: 'rx', brief: '1.用于心房颤动、心房扑动时控制心室率。2.围手术期高血压。3.窦性心动过速。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'alpha-beta-receptor-antagonist') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '阿罗洛尔(片剂)', genericName: '阿罗洛尔', icon: 'rx', brief: '1.原发性高血压(轻度~中度)。2.心绞痛。3.心动过速性心律失常。4.原发性震颤。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '卡维地洛(片剂，胶囊)', genericName: '卡维地洛', icon: 'rx', brief: '原发性高血压，心功能不全。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '拉贝洛尔(片剂)', genericName: '拉贝洛尔', icon: 'rx', brief: '1.各种类型高血压，尤其是高血压危象。也用于伴有冠心病的高血压及伴有心绞痛或心衰史的高血压。2.外科手术前控制血压。3.嗜铬细胞瘤的降压治疗。 4.妊娠高血压。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'vascular-selective-calcium-antagonist') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '氨氯地平(片剂，胶囊)', genericName: '氨氯地平', icon: 'rx', brief: '1.高血压，可单独应用或与其他抗高血压药物联合应用。2.冠心病:慢性稳定性心绞痛，血管痉挛性心绞痛(变异型心绞痛)，经血管造影证实的冠心病。 ', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '左旋氨氯地平(片剂)', genericName: '左旋氨氯地平', icon: 'rx', brief: '1.高血压病。2.慢性稳定性心绞痛及变异型心绞痛。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: 'L-门冬氨酸氨氯地平(片剂)', genericName: 'L-门冬氨酸氨氯地平', icon: 'rx', brief: '高血压。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '氨氯地平阿托伐他汀钙(片剂)', genericName: '阿托伐他汀钙', icon: 'rx', brief: '需氨氯地平和阿托伐他汀联合治疗的患者。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '尼莫地平(片剂,胶囊,注射剂)', genericName: '尼莫地平', icon: 'rx', brief: '1.预防和治疗动脉瘤性蛛网膜下隙出血后脑血管痉挛引起的缺血性神经损伤。 2.治疗老年性脑功能障碍。3.缺血性脑血管病、偏头痛、轻度蛛网膜下隙出血所致脑血管痉挛，突发性耳聋。4.血管性、紧张性和丛集性以及混合型头痛疼痛。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-6`, name: '尼群地平(片剂，软胶囊)', genericName: '尼群地平', icon: 'rx', brief: '高血压。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-7`, name: '尼群洛尔(片剂)', genericName: '尼群洛尔', icon: 'rx', brief: '轻中度原发性高血压。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-8`, name: '硝苯地平(胶囊,缓释片,控释片,缓释胶囊)', genericName: '尼莫地平', icon: 'rx', brief: '高血压，冠心病，慢性稳定型心绞痛。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-9`, name: '贝尼地平(片剂)', genericName: '贝尼地平', icon: 'rx', brief: '轻、中度原发性高血压。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-10`, name: '拉西地平(片剂)', genericName: '拉西地平', icon: 'rx', brief: '高血压。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-11`, name: '乐卡地平(片剂) ', genericName: '乐卡地平', icon: 'rx', brief: '轻、中度原发性高血压。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-12`, name: '尼卡地平(片剂，缓释片，缓释胶囊，注射剂)', genericName: '尼卡地平', icon: 'rx', brief: '高血压、劳力型心绞痛。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-13`, name: '西尼地平(片剂，胶囊)', genericName: '西尼地平', icon: 'rx', brief: '高血压。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'cardiac-selective-calcium-antagonist') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '地尔硫䓬(片剂,缓释胶囊,缓释片,注射剂)', genericName: '地尔硫䓬', icon: 'rx', brief: '1.室上性心动过速。2.手术时异常高血压的急救处置。3.高血压急症。4.不稳定性心绞痛。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '维拉帕米(片剂,缓释片,缓释胶囊,注射剂)', genericName: '维拉帕米', icon: 'rx', brief: '1.心绞痛。2.心律失常。3.原发性高血压。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'renin-angiotensin-system-agents') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '卡托普利(片剂，胶囊)', genericName: '卡托普利', icon: 'rx', brief: '高血压症，心力衰竭。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '依那普利(片剂，胶囊)', genericName: '依那普利', icon: 'rx', brief: '1.各期原发性高血压。2.肾血管性高血压。3.各级心力衰竭。4.预防症状性心衰。5.预防左心室功能不全病人冠状动脉缺血事件。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '贝那普利(片剂，胶囊)', genericName: '贝那普利', icon: 'rx', brief: '1.各期高血压。2.充血性心力衰竭。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '福辛普利(片剂，胶囊)', genericName: '福辛普利', icon: 'rx', brief: '高血压和心力衰竭。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '赖诺普利(片剂，胶囊)', genericName: '赖诺普利', icon: 'rx', brief: '1.原发性高血压及肾血管性高血压。2.充血性心力衰竭。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-6`, name: '雷米普利(片剂)', genericName: '雷米普利', icon: 'rx', brief: '1.原发性高血压。2.充血性心力衰竭。3.急性心肌梗死后出现的轻到中度心力衰竭', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-7`, name: '咪达普利(片剂)', genericName: '咪达普利', icon: 'rx', brief: '1.原发性高血压。2.肾实质性病变所致继发性高血压。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-8`, name: '培哚普利(片剂)', genericName: '培哚普利', icon: 'rx', brief: '高血压、充血性心力衰竭。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-9`, name: '氨氯地平贝那普利I(I)(片剂)', genericName: '贝那普利I(I)', icon: 'rx', brief: '高血压，适用于单独服用氨氯地平或者贝那普利不能满意控制血压的患者。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-10`, name: '贝那普利氢氯噻嗪(片剂)', genericName: '贝那普利氢氯噻嗪', icon: 'rx', brief: '高血压，适用于单一治疗不能达到满意疗效的病人，也可用于2个单药相应剂量联合使用的替代治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-11`, name: '复方卡托普利(片剂)', genericName: '卡托普利', icon: 'rx', brief: '1.高血压，可单独应用或与其他降压药合用。2.心力衰竭，可单独应用或与强心利尿药合用。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-12`, name: '赖诺普利氢氯噻嗪(片剂)', genericName: '赖诺普利氢氯噻嗪', icon: 'rx', brief: '高血压，适用于赖诺普利或氢氯噻嗪单独治疗不能满意控制血压的患者，也适用于2单药联合治疗获得满意疗效后的替代治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-13`, name: '依那普利氢氯噻嗪(片剂)', genericName: '依那普利氢氯噻嗪', icon: 'rx', brief: '用于单一药物治疗不能有效控制血压，需要联合用药治疗的患者。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-14`, name: '依那普利叶酸', genericName: '依那普利叶酸', icon: 'rx', brief: '高血压。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'angiotensin-receptor-antagonist') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '氧沙坦(片剂，胶囊)', genericName: '氧沙坦', icon: 'rx', brief: '原发性高血压。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '氯沙坦氢氯噻嗪(片剂)', genericName: '氯沙坦氢氯噻嗪', icon: 'rx', brief: '高血压。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '缬沙坦(片剂，胶囊)', genericName: '缬沙坦', icon: 'rx', brief: '轻、中度原发性高血压。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '缬沙坦氨氯地平(I)(片剂)', genericName: '缬沙坦氨氯地平(I)', icon: 'rx', brief: '原发性高血压，用于单药治疗不能充分控制血压的患者。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '缬沙坦氢氯噻嗪(片剂，胶囊)', genericName: '缬沙坦氢氯噻嗪', icon: 'rx', brief: '用于治疗单一药物不能充分控制血压的轻中度原发性高血压。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-6`, name: '厄贝沙坦(片剂，胶囊)', genericName: '厄贝沙坦', icon: 'rx', brief: '高血压。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-7`, name: '厄贝沙坦氢氯噻嗪(片剂，胶囊)', genericName: '厄贝沙坦氢氯噻嗪', icon: 'rx', brief: '原发性高血压，用于治疗单用厄贝沙坦或氢氯噻嗪不能有效控制血压的患者。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-8`, name: '坎地沙坦酯(片剂，胶囊)', genericName: '坎地沙坦酯', icon: 'rx', brief: '原发性高血压。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-9`, name: '替米沙坦(片剂，胶囊)', genericName: '替米沙坦', icon: 'rx', brief: '成年人原发性高血压。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-10`, name: '替米沙坦氢氯噻嗪(片剂，胶囊)', genericName: '替米沙坦氢氯噻嗪', icon: 'rx', brief: '原发性高血压。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-11`, name: '奥美沙坦酯(片剂，胶囊)', genericName: '奥美沙坦酯', icon: 'rx', brief: '高血压。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-12`, name: '奥美沙坦酯氢氯噻嗪(片剂)', genericName: '奥美沙坦酯氢氯噻嗪', icon: 'rx', brief: '高血压。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'hmg-coa-reductase-inhibitor') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '辛伐他汀(片剂，胶囊)', genericName: '辛伐他汀', icon: 'rx', brief: '高血脂、冠心病。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '阿托伐他汀(片剂，胶囊)', genericName: '阿托伐他汀', icon: 'rx', brief: '高胆固醇血症、冠心病。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '氟伐他汀(胶囊，缓释片)', genericName: '氟伐他汀', icon: 'rx', brief: '饮食未能完全控制的原发性高胆固醇血症和混合型血脂异常的患者。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '洛伐他汀(片剂，胶囊)', genericName: '洛伐他汀', icon: 'rx', brief: '高胆固醇血症和混合型高脂血症', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '匹伐他汀(片剂)', genericName: '匹伐他汀', icon: 'rx', brief: '高胆固醇症、家族性高胆固醇症。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-6`, name: '普伐他汀(片剂，胶囊)', genericName: '普伐他汀', icon: 'rx', brief: '饮食限制仍不能控制的原发性高胆固醇血症或合并有高甘油三酯血症患者。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'fibrates') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '苯扎贝特(片剂，胶囊)', genericName: '苯扎贝特', icon: 'rx', brief: '原发性高脂血症；主要疾病(如糖尿病等)治疗后仍不能改善的继发性高脂血症。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '非诺贝特(I、Ⅱ)(片剂，胶囊)', genericName: '阿托伐他汀', icon: 'rx', brief: '高胆固醇血症、冠心病。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '吉非罗齐(片剂，胶囊)', genericName: '氟伐他汀', icon: 'rx', brief: '饮食未能完全控制的原发性高胆固醇血症和混合型血脂异常的患者。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'other-lipid-regulating-drugs') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '阿昔莫司(分散片，胶囊）', genericName: '阿昔莫司', icon: 'rx', brief: '高甘油三酯血症，高胆固醇血症，高甘油三酯和高胆固醇血症。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '普罗布考(片剂)', genericName: '普罗布考', icon: 'rx', brief: '高胆固醇血症。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '依折麦布(片剂)', genericName: '依折麦布', icon: 'rx', brief: '原发性高胆固醇血症、纯合子家族性高胆固醇血症、纯合子谷甾醇血症，限用于他汀类药物治疗效果不佳或作为不耐受患者的二线用药。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'emollient-protective') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '尿素(软膏，乳膏)', genericName: '尿素', icon: 'otc', brief: '皮肤角化症，手足皲裂，干皮症、鱼鳞病等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '苯甲酸+水杨酸+冰片', genericName: '苯甲酸+水杨酸+冰片', icon: 'rx', brief: '手癣、足癣、体癣等皮肤真菌感染及炎症瘙痒。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '鞣酸+水杨酸+硼酸', genericName: '鞣酸+水杨酸+硼酸', icon: 'rx', brief: '皮肤炎症、感染及瘙痒性疾病。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '水杨酸+苯甲酸+硼酸', genericName: '水杨酸+苯甲酸+硼酸', icon: 'rx', brief: '皮肤真菌感染、炎症及瘙痒性疾病。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '水杨酸+氧化锌', genericName: '水杨酸+氧化锌', icon: 'rx', brief: '手癣、足癣、体癣、股癣。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-6`, name: '氧化锌(软育)', genericName: '氧化锌', icon: 'otc', brief: '急性或亚急性皮炎、湿疹、痱子及轻度、小面积的皮肤溃疡。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-7`, name: '肝素钠(乳膏) +维生素E', genericName: '肝素钠+维生素E', icon: 'rx', brief: '用于早期冻疮、皲裂、溃疡、湿疹及浅表性静脉炎和软组织损伤。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'wound-ulcer-therapy') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '贝复济', genericName: '贝复济', icon: 'rx', brief: '烧伤创面、慢性创面和新鲜创面。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '重组人表皮生长因子(外用冻干制剂，凝胶剂，外用溶液)', genericName: '重组人表皮生长因子', icon: 'rx', brief: '1.烧烫灼伤创面，残余小创面，供皮区创面等的治疗。2.各类慢性溃疡创面等。3.各类新鲜及难愈性皮肤创面的治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '重组人酸性成纤维细胞生长因子(外用冻干制剂)', genericName: '重组人酸性成纤维细胞生长因子', icon: 'rx', brief: '用于烧伤创面(包括浅I度、深I度、肉芽创面)、慢性创面(包括慢性肉芽创面、溃疡和褥疮等)和新鲜创面(包括外伤、手术伤等)。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'psoriasis-therapy') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '阿维A(胶囊)', genericName: '阿维A', icon: 'rx', brief: '1.严重的银屑病，包括红皮病型银屑病、脓疱型银屑病等。2.其他角化性皮肤病。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '地蒽酚(软膏)', genericName: '地蒽酚', icon: 'rx', brief: '主要治疗银屑病、慢性湿疹等皮肤病，抑制表皮增生及炎症反应。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '甲氧沙林(片剂，外用溶液剂)', genericName: '甲氧沙林', icon: 'rx', brief: '白癜风、银屑病的治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '卡泊三醇(软膏，搽剂)', genericName: '卡泊三醇', icon: 'rx', brief: '寻常性银屑病(牛皮癣)。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'antibacterial-chemotherapeutic') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '阿昔洛韦(乳膏,凝胶)', genericName: '阿昔洛韦', icon: 'rx', brief: '单纯疱疹或带状疱疹感染。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '喷昔洛韦(乳膏，凝胶)', genericName: '喷昔洛韦', icon: 'rx', brief: '口唇或面部单纯疱疹、生殖器疱疹。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '夫西地酸(乳膏，软膏)', genericName: '夫西地酸', icon: 'rx', brief: '由葡萄球菌、链球菌、痤疮丙酸杆菌、极小棒状杆菌及其他敏感菌引起的皮肤感染，包括:脓疱疮，疖，痈，甲沟炎，创伤感染，须疮，汗腺炎，红癣，毛囊炎，寻像性痤疮，本品适用于面部和头部等感染而无碍外观。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '复方多粘菌素B(软膏）', genericName: '多粘菌素B', icon: 'rx', brief: '预防皮肤割伤、擦伤、烧烫伤、手术伤口等皮肤创面的细菌感染，临时解除疼痛和不适。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '磺胺嘧啶银(软膏)', genericName: '磺胺嘧啶银', icon: 'rx', brief: '用于烧伤创面感染及皮肤溃疡，具抗菌促愈合作用。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'dermatological-medications') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '磺胺嘧啶锌(凝胶)', genericName: '磺胺嘧啶锌', icon: 'rx', brief: '预防及治疗I、II度烧伤继发创面感染。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '复方磺胺嘧啶锌(凝胶)', genericName: '磺胺嘧啶锌', icon: 'rx', brief: '局部用于烧、烫伤所致的1、I度、深I度清洁创面及外伤性创面。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '金霉素(软膏)', genericName: '金霉素', icon: 'rx', brief: '脓疱疮等化脓性皮肤病，轻度小面积烧伤及溃疡面的感染。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '克林霉素(外用溶液剂)', genericName: '克林霉素', icon: 'rx', brief: '寻常痤疮。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '环丙沙星(乳膏,凝胶)', genericName: '环丙沙星', icon: 'rx', brief: '脓疱疮、疖肿、毛囊炎、湿疹合并感染、外伤感染、癣病合并感染及其他化脓性皮肤感染等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-6`, name: '莫匹罗星(软膏)', genericName: '莫匹罗星', icon: 'rx', brief: '革兰阳性球菌引起的皮肤感染。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-7`, name: '四环素(软膏)', genericName: '四环素', icon: 'rx', brief: '敏感革兰阳性菌、革兰阴性菌所致的皮肤表面感染。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-8`, name: '新霉素(软膏)', genericName: '新霉素', icon: 'rx', brief: '敏感细菌所致脓疱疮等化脓性皮肤病及烧伤、溃疡面的细菌性感染。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-9`, name: '氟尿嘧啶(乳膏)', genericName: '氟尿嘧啶', icon: 'rx', brief: '皮肤癌，外阴白斑，乳腺癌的胸壁转移等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-10`, name: '鬼白毒素(软膏，外用溶液剂)', genericName: '鬼白毒素', icon: 'rx', brief: '男、女外生殖器及肛门周围部位的尖锐湿疣。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-11`, name: '氟轻松(软膏，乳膏)', genericName: '氟轻松', icon: 'rx', brief: '过敏性皮炎、异位性皮炎、接触性皮炎、脂溢性皮炎、湿疹、皮肤瘙痒症、 屑病、神经性皮炎等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-12`, name: '氢化可的松(乳膏）', genericName: '氢化可的松', icon: 'rx', brief: '过敏性、非感染性皮肤病和一些增生性皮肤疾病。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-13`, name: '丁酸氢化可的松(乳膏)', genericName: '丁酸氢化可的松', icon: 'rx', brief: '过敏性皮炎、脂溢性皮炎、过敏性湿疹及苔藓样瘙痒症等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-14`, name: '倍氯米松(乳膏)', genericName: '倍氯米松', icon: 'rx', brief: '过敏性与炎症性皮肤病和相关疾病。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-15`, name: '地奈德(乳膏)', genericName: '地奈德', icon: 'rx', brief: '各种皮肤病，如接触性皮炎、神经性皮炎、脂溢性皮炎、湿疹、银屑病、扁平苔藓、单纯性苔藓、汗疱症等引起的皮肤炎症和皮肤瘙痒的治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-16`, name: '地塞米松(乳膏)', genericName: '地塞米松', icon: 'rx', brief: '过敏性和自身免疫性炎症性疾病。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-17`, name: '丙酸氯倍他索(乳膏)', genericName: '丙酸氯倍他索', icon: 'rx', brief: '慢性湿疹、银屑病、扁平苔藓、盘状红斑狼疮、神经性皮炎、掌跖脓疱病等皮质类固醇外用治疗有效的皮肤病的短期治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-18`, name: '复方曲安缩松(乳膏)', genericName: '曲安缩松', icon: 'rx', brief: '神经性皮炎、慢性湿疹、皲裂性湿疹、脂溢性皮炎瘙痒及牛皮癣和扁平苔藓。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-19`, name: '哈西奈德(软膏，乳膏，外用溶液剂)', genericName: '哈西奈德', icon: 'rx', brief: '接触性湿疹、异位性皮炎、神经性皮炎、面积不大的银屑病、硬化性萎缩性苔藓、扁平苔藓、盘状红斑性狼疮、脂溢性皮炎(非面部)、肥厚性瘢痕。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-20`, name: '糠酸莫米松(乳膏)', genericName: '糠酸莫米松', icon: 'rx', brief: '湿疹、神经性皮炎、异位性皮炎及皮肤瘙痒症。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-21`, name: '卤米松(乳膏)', genericName: '卤米松', icon: 'rx', brief: '非感染性炎症性皮肤病，如脂溢性皮炎、接触性皮炎、异位性皮炎、局限性神经性皮炎、钱币状皮炎和寻常型银屑病。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-22`, name: '缩性苔', genericName: '缩性苔', icon: 'rx', brief: '慢性炎症性皮肤病，皮肤萎缩硬化，瘙痒。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-23`, name: '曲安奈德(乳膏)', genericName: '曲安奈德', icon: 'rx', brief: '过敏性皮炎、湿疹、神经性皮炎、脂溢性皮炎及瘙痒症。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'antimicrobial-disinfectant') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '高锰酸钾(片剂)', genericName: '高锰酸钾', icon: 'otc', brief: '急性皮炎或急性湿疹，特别是伴继发感染的湿敷，清洗小面积溃疡。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '过氧化氢(溶液剂)', genericName: '过氧化氢', icon: 'rx', brief: '化脓性外耳道炎和中耳炎、口腔炎、齿龈脓漏、扁桃体炎及清洁伤口。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '诺氟沙星(乳膏，软膏)', genericName: '诺氟沙星', icon: 'rx', brief: '1.敏感菌所致的皮肤软组织感染，如脓疱疮、湿疹感染、足癣感染、毛囊炎疖肿等。2.可控制烧伤肉芽创面感染，为植皮创造条件。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '硼酸(软膏，外用溶液剂)', genericName: '硼酸', icon: 'otc', brief: '轻度、小面积急性湿疹、急性皮炎、脓疱疮、褥疮。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '依沙吖啶(软膏，外用溶液剂)', genericName: '依沙吖啶', icon: 'rx', brief: '各种小面积创伤、溃烂及感染性皮肤病。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'antimicrobial-disinfectant') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '高锰酸钾(片剂)', genericName: '高锰酸钾', icon: 'otc', brief: '急性皮炎或急性湿疹，特别是伴继发感染的湿敷，清洗小面积溃疡。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '过氧化氢(溶液剂)', genericName: '过氧化氢', icon: 'rx', brief: '化脓性外耳道炎和中耳炎、口腔炎、齿龈脓漏、扁桃体炎及清洁伤口。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '诺氟沙星(乳膏，软膏)', genericName: '诺氟沙星', icon: 'rx', brief: '1.敏感菌所致的皮肤软组织感染，如脓疱疮、湿疹感染、足癣感染、毛囊炎疖肿等。2.可控制烧伤肉芽创面感染，为植皮创造条件。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '硼酸(软膏，外用溶液剂)', genericName: '硼酸', icon: 'otc', brief: '轻度、小面积急性湿疹、急性皮炎、脓疱疮、褥疮。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '依沙吖啶(软膏，外用溶液剂)', genericName: '依沙吖啶', icon: 'rx', brief: '各种小面积创伤、溃烂及感染性皮肤病。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'antiacne-preparations') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '红霉素(软膏)', genericName: '红霉素', icon: 'otc', brief: '脓疱疮等化脓性皮肤病、小面积烧伤、溃疡面的感染和寻常痤疮。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '维A酸(乳膏)', genericName: '维A酸', icon: 'rx', brief: '寻常痤疮、特别是黑头粉刺皮损，老年性、日光性或药物性皮肤萎缩，鱼鳞病及各种角化异常及色素过度沉着性皮肤病、银屑病。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '异维A酸(胶丸，凝胶)', genericName: '异维A酸', icon: 'rx', brief: '痤疮、粉刺。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '阿达帕林(凝胶)', genericName: '阿达帕林', icon: 'rx', brief: '治疗以粉刺、丘疹和脓疱为主要表现的寻常型痤疮，亦可用于治疗面部、胸和背部的痤疮', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '过氧苯甲酰(凝胶，乳膏)', genericName: '过氧苯甲酰', icon: 'rx', brief: '治疗痤疮，具杀菌、抗炎及去角质作用。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-6`, name: '林可霉素维B乳膏(软膏)', genericName: '林可霉素维B', icon: 'rx', brief: '外科烧伤及敏感菌所引起的各种皮肤感染。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-7`, name: '硫黄(软膏)', genericName: '硫黄', icon: 'otc', brief: '疥疮、头癣、痤疮、脂溢性皮炎、单纯糠疹、慢性湿疹。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-8`, name: '炉甘石(外用溶液剂)', genericName: '炉甘石', icon: 'otc', brief: '急性瘙痒性皮肤病，如湿疹和痱子。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-9`, name: '鱼石脂(软膏)', genericName: '鱼石脂', icon: 'otc', brief: '治疗疖肿、毛囊炎等皮肤感染，具消炎、消肿、促排脓作用。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-10`, name: '吡美莫司(乳膏)', genericName: '吡美莫司', icon: 'rx', brief: '无免疫受损的2岁及2岁以上轻度至中度异位性皮炎(湿疹)。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-11`, name: '多塞平(乳膏)', genericName: '多塞平', icon: 'rx', brief: '慢性单纯性苔藓，局限性瘙痒症，恶急性、慢性湿疹及异位性皮炎引起的瘙痒。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-12`, name: '氢醒(乳膏)', genericName: '氢醒', icon: 'rx', brief: '黄褐斑、雀斑及炎症后色素沉着斑的治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-13`, name: '他克莫司(软膏)', genericName: '他克莫司', icon: 'rx', brief: '中到重度特应性皮炎。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'gynecological-antimicrobial') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '甲硝唑(阴道泡腾片,栓剂,凝胶)', genericName: '甲硝唑', icon: 'rx', brief: '厌氧菌性阴道病、滴虫性阴道炎及混合感染。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '复方甲硝唑，甲硝维参(阴道栓，阴道泡腾片)', genericName: '复方甲硝唑，甲硝维参', icon: 'rx', brief: '滴虫性阴道炎及细菌性阴道病。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '替硝唑(阴道泡腾片，栓剂)', genericName: '替硝唑', icon: 'rx', brief: '滴虫性阴道炎及细菌性阴道病。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '克霉唑(阴道片，栓剂)', genericName: '克霉唑', icon: 'rx', brief: '念珠菌性外阴阴道病。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '咪康唑(栓剂，阴道片，阴道泡腾片，阴道软胶囊)', genericName: '咪康唑', icon: 'rx', brief: '念珠菌性外阴阴道病和革兰阳性细菌引起的双重感染。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-6`, name: '益康唑(栓剂)', genericName: '益康唑', icon: 'rx', brief: '念珠菌性外阴阴道病。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-7`, name: '制霉素(阴道泡腾片，栓剂)', genericName: '制霉素', icon: 'rx', brief: '念珠菌性外阴阴道病。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-8`, name: '复方莪术油(栓剂)', genericName: '复方莪术油', icon: 'rx', brief: '白色念珠菌阴道感染，霉菌性阴道炎、滴虫性阴道炎、宫颈糜烂。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-9`, name: '聚甲酚磺醛(外用溶液剂，阴道栓)', genericName: '聚甲酚磺醛', icon: 'rx', brief: '1.宫颈糜烂、宫颈炎、各类阴道感染、外阴瘙痒、使用子宫托造成的压迫性溃疡、宫颈息肉切除或切片检查后的止血，尖锐湿疣及加速电凝治疗后的伤口愈合。2.乳腺炎的预防。3.皮肤伤口与病变的局部治疗。4.口腔黏膜和齿龈的炎症，口腔溃疡及扁桃体切除后的止血。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-10`, name: '硝呋太尔(片剂，胶囊，阴道片)', genericName: '硝呋太尔', icon: 'rx', brief: '由细菌、滴虫、霉菌和念珠菌引起的外阴、阴道感染和白带增多及泌尿系统感染，消化道阿米巴病及贾第虫病。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-11`, name: '硝呋太尔制霉素(阴道软胶囊)', genericName: '硝呋太尔制霉素', icon: 'rx', brief: '由细菌、滴虫、念珠菌引起的外阴、阴道感染和阴道混合性细菌感染。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'other-gynecological') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '麦角新碱(注射剂)', genericName: '麦角新碱', icon: 'rx', brief: '1.产后或流产后预防和治疗由于子宫收缩无力或缩复不良所致子宫出血。2.产后子宫复原不全，加速复原。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '米索前列醇', genericName: '米索前列醇', icon: 'rx', brief: '与米非司酮序贯合并使用，可用于终止停经49天内的早期妊娠。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '依沙吖啶', genericName: '依沙吖啶', icon: 'rx', brief: '终止12~26周妊娠。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '地诺前列酮(栓剂)', genericName: '地诺前列酮', icon: 'rx', brief: '妊娠足月时促官颈成熟。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '卡前列甲酯(栓剂)', genericName: '卡前列甲酯', icon: 'rx', brief: '1.与米非司酮等序贯使用，用于终止早期妊娠。2.预防和治疗官缩弛缓所引起的产后出血。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-6`, name: '卡前列素氨丁三醇(注射剂)', genericName: '卡前列素氨丁三醇', icon: 'rx', brief: '用于治疗产后子宫收缩乏力性出血，也可用于终止妊娠或引产，促进子宫收缩。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-7`, name: '利托君(片剂，注射剂)', genericName: '利托君', icon: 'rx', brief: '预防妊娠20周以后的早产。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-8`, name: '乳酸菌(乳杆菌活菌)(阴道胶囊)', genericName: '乳酸菌', icon: 'rx', brief: '由菌群紊乱引起的阴道病。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-9`, name: '溴隐亭(片剂)', genericName: '溴隐亭', icon: 'rx', brief: '1.内分泌系统疾病:泌乳素依赖性月经周期紊乱和不育症、闭经、月经过少、黄体功能不足和药物诱导的高泌乳素症。2.非催乳素依赖性不育症:多囊性卵巢综合征、与扰雌激素联合运用治疗无排卵症。3.高泌乳素瘤。4.肢端肥大症。5.预防产后乳腺炎。6.良性乳腺疾病:缓和或减轻经前综合征及乳腺结节、乳腺疾病相关性乳腺疼痛。7.自发性和脑炎后所致帕金森病。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'androgen') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '甲睾酮', genericName: '甲睾酮', icon: 'rx', brief: '原发性或继发性男性性功能低减及绝经期后女性晚期乳腺癌的姑息性治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '丙酸睾酮(注射剂)', genericName: '丙酸睾酮', icon: 'rx', brief: '1.原发性或继发性男性性功能减低(低下)。2.男性青春期发育迟缓。3.绝经期后女性晚期乳腺癌的姑息性治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '普拉睾酮(注射剂)', genericName: '普拉睾酮', icon: 'rx', brief: '妊娠足月引产前使官颈成熟。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '十一酸睾酮(注射剂，软胶囊)', genericName: '十一酸睾酮', icon: 'rx', brief: '1.原发性或继发性男性性功能减退。2.男孩体质性青春期延迟。3.乳腺癌转女性患者的姑息性治疗。4.再生障碍性贫血的辅助治疗。5.中老年部分雄性激素缺乏症骨质疏松症。6.类风湿性关节炎。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'estrogen') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '己烯雌酚(片剂，注射剂)', genericName: '己烯雌酚', icon: 'rx', brief: '1.补充体内雌激素不足。2.乳腺癌、绝经后及晚期乳腺癌、不能进行手术治疗者。3.前列腺癌，不能手术治疗的晚期患者。4.预防产后泌乳、退乳。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '炔雌醇(片剂)', genericName: '炔雌醇', icon: 'rx', brief: '1.补充雌激素不足，治疗女性性腺功能不良、闭经、更年期综合征等。2.晚期乳腺癌(绝经期后妇女)、晚期前列腺癌的治疗。3.与孕激素类药合用，能抑制排卵，用于避孕。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '雌二醇(凝胶)', genericName: '雌二醇', icon: 'rx', brief: '雌激素缺乏引起的各种症状，尤其是用于与绝经有关的症状。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '苯甲酸雌二醇(注射剂)', genericName: '苯甲酸雌二醇', icon: 'rx', brief: '1.补充雌激素不足。2.晚期前列腺癌。3.与孕激素类药合用，能抑制排卵。4.闭经、月经异常、功能性子宫出血、子官发育不良。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '戊酸雌二醇(片剂)', genericName: '戊酸雌二醇', icon: 'rx', brief: '绝经后的更年期症状，卵巢切除后、非癌性疾病放射性去势后的雌激素不足。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-6`, name: '结合雌激素(片剂)', genericName: '结合雌激素(片剂)', icon: 'rx', brief: '1.中-重度与绝经相关的血管舒缩症状。2.外阴和阴道萎缩。3.因性腺功能减退、去势或原发性卵巢功能衰退所致的雌激素低下症。4.某些女性和男性的转移性乳房癌。 5.晚期雄激素依赖性前列腺癌。6.预防骨质疏松。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-7`, name: '尼尔雌醇(片剂)', genericName: '尼尔雌醇', icon: 'rx', brief: '雌激素缺乏引起的绝经期或更年期综合征。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-8`, name: '普罗雌烯(阴道胶囊，阴道软胶囊，乳膏)', genericName: '普罗雌烯', icon: 'rx', brief: '1.因雌激素不足引起的阴道萎缩。2.宫颈、阴道和外阴的黏膜部分因分娩、局部手术或物理疗法等引起损伤的迁延不愈，结痂延迟。3.外阴、前庭部及阴道环部的萎缩性病变。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-9`, name: '替勃龙(片剂)', genericName: '替勃龙', icon: 'rx', brief: '更年期综合征。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'progestogen') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '黄体酮(注射剂,胶囊,栓剂)', genericName: '己烯雌酚', icon: 'rx', brief: '月经失调，如闭经和功能性子宫出血、黄体功能不足、先兆流产和习惯性流产、 经前期紧张综合征的治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '甲地孕酮(片剂，胶囊)', genericName: '炔雌醇', icon: 'rx', brief: '月经不调、功能性子宫出血、子宫内膜异位症；晚期乳腺癌和子宫内膜痛。 亦可用于短效复方口服避孕片的孕激素成分。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '甲羟孕酮(片剂,胶囊,注射剂)', genericName: '雌二醇', icon: 'rx', brief: '雌激素缺乏引起的各种症状，尤其是用于与绝经有关的症状。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '地屈孕酮(片剂)', genericName: '地屈孕酮', icon: 'rx', brief: '用于治疗内源性孕酮不足引起的痛经、子宫内膜异位症、先兆流产及黄体不足所致不孕症等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '烃诺酮(片剂，滴丸)', genericName: '烃诺酮', icon: 'rx', brief: '月经不调、子宫功能出血、子宫内膜异位症等:单方或与雌激素合用能抑制排卵，作避孕药。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-6`, name: '烯丙雌醇(片剂)', genericName: '烯丙雌醇', icon: 'rx', brief: '先兆流产，习惯性流产，先兆早产。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-7`, name: '炔雌醇环丙孕酮(片剂）', genericName: '炔雌醇环丙孕酮', icon: 'rx', brief: '女性口服避孕。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-8`, name: '苯丙酸诺龙(注射剂)', genericName: '苯丙酸诺龙', icon: 'rx', brief: '1.女性晚期乳腺癌姑息性治疗。2.伴有蛋白分解的消耗性疾病的治疗。 ', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-9`, name: '司坦唑醇(片剂)', genericName: '司坦唑醇', icon: 'rx', brief: '1.遗传性血管神经性水肿的预防和治疗。2.严重创伤、慢性感染、营养不良等', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-10`, name: '绒促性素(注射剂)', genericName: '绒促性素', icon: 'rx', brief: '1.青春期前隐睾症的诊断和治疗。2.垂体功能低下所致的男性不育。3.垂体促性腺激素不足所致的女性无排卵性不孕症。4.用于体外受精以获取多个卵母细胞。5.女性黄体功能不全的治疗。6.功能性子宫出血、妊娠早期先兆流产、习惯性流产。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-11`, name: '尿促性素(注射剂)', genericName: '尿促性素', icon: 'rx', brief: '促性腺激素分泌不足所致的原发性或继发性闭经、无排卵所致的不孕症等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-12`, name: '氯米芬(片剂，胶囊)', genericName: '氯米芬', icon: 'rx', brief: '1.治疗无排卵的女性不育症。2.治疗黄体功能不足。3.测试卵集功能。4.探测性下丘脑-垂体-性腺轴的功能异常。5.治疗因精子过少的男性不育。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-13`, name: '达那唑', genericName: '达那唑', icon: 'rx', brief: '子宫内膜异位症的治疗，也可用于治疗纤维囊性乳腺病、自发性血小板减少性紫癜、遗传性血管性水肿、系统性红斑狼疮、男子女性化乳房、青春期性早熟。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-14`, name: '雷洛昔芬(片剂)', genericName: '雷洛昔芬', icon: 'rx', brief: '预防和治疗绝经后妇女的骨质疏松症。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-15`, name: '米非司酮(片剂，胶囊)', genericName: '米非司酮', icon: 'rx', brief: '无保护性生活后或避孕措施失败后72小时以内预防妊娠的临床补救措施。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-16`, name: '孕三烯酮(胶囊)', genericName: '孕三烯酮', icon: 'rx', brief: '1.子宫内膜异位症。2.用作探亲避孕或事后避孕药。3.对于早期妊娠，与前列腺素合用可提高引产成功率。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'corticotropin-pituitary-hypothalamic') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '促皮质素', genericName: '促皮质素', icon: 'rx', brief: '1.活动性风湿病、类风湿性关节炎、红斑狼疮等胶原性疾病。2.严重的支气管哮喘、严重皮炎等过敏性疾病及急性白血病、霍奇金病等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '重组人生长激素(注射剂)', genericName: '重组人生长激素(注射剂)', icon: 'rx', brief: '1.因内源性生长激素缺乏所引起的儿童生长缓慢。2.重度烧伤。3.已明确的下丘脑-垂体疾病所致的生长激素缺乏症和经2周不同的生长激素刺激试验确诊的生长激素显著缺乏。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '垂体后叶', genericName: '垂体后叶', icon: 'rx', brief: '1.肺、支气管出血、消化道出血、产科催产及产后收缩子官、止血等。2.腹腔手术后肠道麻痹。3.尿崩症以及减少排尿量。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '去氨加压素(片剂，注射剂)', genericName: '去氨加压素', icon: 'rx', brief: '1.中枢性尿崩症以及颅外伤或手术所致暂时性尿崩症。2.肾脏浓缩功能试验尿崩症的诊断和鉴别诊断。3.6岁及以上患者夜间遗尿症。4.血友病A、血管性血友病。5.在介人性治疗或诊断性手术前，使延长的出血时间缩短或恢复正常。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '鞣酸加压素(注射剂)', genericName: '鞣酸加压素', icon: 'rx', brief: '中枢性尿崩症。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-6`, name: '缩宫素(注射剂,喷雾剂)', genericName: '缩宫素', icon: 'rx', brief: '1.引产、催产、产后及流产后因宫缩无力或缩复不良而引起的子官出血。2.了解胎盘储备功能(催产素激惹试验)。3.协助产妇产后乳腺分泌的乳汁排出。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-7`, name: '卡贝缩宫素(注射剂)', genericName: '卡贝缩宫素', icon: 'rx', brief: '选择性硬膜外或腰麻下剖官产术后，以预防子宫收缩乏力和产后出血。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-8`, name: '奥曲肽(注射剂)', genericName: '奥曲肽', icon: 'rx', brief: '1.肢端肥大症。2.缓解与功能性胃肠胰内分泌瘤有关的症状和体征。3.预防胰常用药物使用方法速查手册腺手术后并发症。4.与内镜、硬化剂等特殊手段联合用于肝硬化所致的食管-胃静脉曲张出血的紧急治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-9`, name: '生长抑素(注射剂)', genericName: '生长抑素', icon: 'rx', brief: '严重急性食管静脉曲张出血；严重急性胃或十二指肠溃疡出血，或并发急性摩烂性胃炎或出血性胃炎；胰、胆和肠瘘的辅助治疗；胰腺术后并发症的预防和治疗；糖尿病酮症酸中毒的辅助治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'urinary') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '黄酮哌酯(片剂，胶囊)', genericName: '黄酮哌酯', icon: 'rx', brief: '治疗泌尿系统感染、结石、前列腺疾病及膀胱过度活动症，通过抗菌、解痉、利尿等机制发挥作用。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '奥昔布宁(片剂，胶囊，缓释片，缓释胶囊)', genericName: '奥昔布宁', icon: 'rx', brief: '无抑制性和反流性神经源性膀胱功能障碍患者与排尿有关的症状缓解。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '非那吡啶(片剂，胶囊)', genericName: '非那吡啶', icon: 'rx', brief: '缓解尿路感染或刺激引起的泌尿道疼痛、尿道口烧灼感、尿急、尿频等不适症状。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '聚苯乙烯磺酸钙(散剂)', genericName: '聚苯乙烯磺酸钙', icon: 'rx', brief: '预防和治疗急、慢性肾功能不全和肾衰患者的高钾血症。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '托特罗定(片剂，胶囊，缓释片，缓释胶囊)', genericName: '托特罗定', icon: 'rx', brief: '因膀胱过度兴奋引起的尿频、尿急或紧迫性尿失禁症状的治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-6`, name: '左卡尼汀(注射剂)', genericName: '左卡尼汀', icon: 'rx', brief: '1.慢性肾衰长期血透患者因继发性肉碱缺乏产生的一系列并发症状。2.防治左卡尼汀缺乏，如慢性肾衰患者因血透析所致的左卡尼汀缺乏；改善心肌缺血，抗心绞痛等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-7`, name: '特拉唑嗪(片剂，胶囊)', genericName: '特拉唑嗪', icon: 'rx', brief: '1.高血压。2.改善良性前列腺增生症患者的排尿症状。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-8`, name: '阿夫唑嗪(片剂，缓释片)', genericName: '阿夫唑嗪', icon: 'rx', brief: '缓解良性前列腺增生症状。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-9`, name: '爱普列特(片剂)', genericName: '爱普列特', icon: 'rx', brief: '良性前列腺增生症。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-10`, name: '非那雄胺(片剂，胶囊，分散片)', genericName: '非那雄胺', icon: 'rx', brief: '1.良性前列腺增生以及预防泌尿系统事件。2.前列腺肥大。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-11`, name: '普适泰(片剂)', genericName: '普适泰', icon: 'rx', brief: '良性前列腺增生，慢性、非细菌性前列腺炎。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-12`, name: '赛洛多辛(胶囊)', genericName: '赛洛多辛', icon: 'rx', brief: '改善良性前列腺增生症引起的症状和体征。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-13`, name: '坦洛新(片剂，胶囊)', genericName: '坦洛新', icon: 'rx', brief: '前列腺增生所致的异常排尿症状。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-14`, name: '萘哌地尔(片剂，胶囊)', genericName: '萘哌地尔', icon: 'rx', brief: '良性前列腺增生引起的排尿障碍。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'corticosteroid-systemic') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '地塞米松，地塞米松磷酸钠，地塞米松棕榈酸酯(片剂，注射剂)', genericName: '地塞米松', icon: 'rx', brief: '1.过敏性与自身免疫性炎症性疾病。2.肾上腺皮质疾病的诊断，地塞米松抑制试验。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '泼尼松(片剂)', genericName: '泼尼松', icon: 'rx', brief: '过敏性与自身免疫性炎症性疾病。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '泼尼松龙(片剂，注射剂)', genericName: '泼尼松龙', icon: 'rx', brief: '1.过敏性与自身免疫性炎症疾病。2.某些感染的综合治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '可的松(片剂)', genericName: '可的松', icon: 'rx', brief: '原发性或继发性肾上腺皮质功能减退症，以及合成糖皮质激素所需酶系缺陷所致的各型先天性肾上腺增生症等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '氢化可的松(片剂，注射剂)', genericName: '氢化可的松', icon: 'rx', brief: '1.肾上腺皮质功能减退症的替代治疗及先天性肾上腺皮质增生症。2.抢救危重患者中毒性感染、过敏性休克、严重的肾上腺皮质功能减退症、结缔组织病、严重的支气管哮喘等过敏性疾病。3.预防和治疗移植物急性排斥反应。4.过敏性、非感染性皮肤病和一些增生性皮肤疾病。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-6`, name: '甲泼尼龙(片剂，注射剂)', genericName: '甲泼尼龙', icon: 'rx', brief: '风湿性疾病、胶原性疾病、皮肤疾病、过敏性疾病、眼部疾病、呼吸道疾病血液病、肿瘤、水肿、胃肠道疾病、神经系统疾病、器官移植等非内分泌失调症。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-7`, name: '倍他米松(片剂，注射剂)', genericName: '倍他米松', icon: 'rx', brief: '女性口服避孕。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-8`, name: '复方倍他米松(注射剂)', genericName: '复方倍他米松', icon: 'rx', brief: '1.类风湿性关节炎、骨关节炎、强直性脊椎炎、关节滑膜囊炎、坐骨神经痛、 腰痛、筋膜炎、腱鞘囊肿等。2.慢性支气管哮喘、花粉症、血管神经性水肿、过敏性气管炎、过敏性鼻炎、药物反应、血清病等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-9`, name: '曲安奈德(注射剂)', genericName: '曲安奈德', icon: 'rx', brief: '变态反应性疾病、皮肤病、类风湿性关节炎、其他结缔组织疾病。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-10`, name: '曲安西龙(片剂)', genericName: '曲安西龙', icon: 'rx', brief: '系统性红斑狼疮等结缔组织病、肾病综合征等免疫性肾脏疾病、特发性血小板减少性紫癜等免疫性疾病及其他疾病。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'thyroid-therapy') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '甲状腺片(片剂)', genericName: '甲状腺片', icon: 'rx', brief: '甲状腺功能减退症。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '左甲状腺素(片剂)', genericName: '左甲状腺素', icon: 'rx', brief: '1.甲状腺肿。2.甲状腺肿切除术后，预防甲状腺肿复发。3.甲状腺功能减退的替代治疗。4.抗甲状腺药物治疗甲状腺功能亢进症的辅助治疗。5.甲状腺癌术后的抑制治疗。6.甲状腺抑制试验。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '甲巯咪唑(片剂)', genericName: '甲巯咪唑', icon: 'rx', brief: '甲状腺功能亢进症的药物治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '丙硫氧嘧啶(片剂，肠溶胶囊)', genericName: '丙硫氧嘧啶', icon: 'rx', brief: '各种类型甲状腺功能亢进症。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '卡比马唑(片剂) ', genericName: '卡比马唑', icon: 'rx', brief: '各种类型的甲状腺功能亢进症。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-6`, name: '高血糖素，生物合成高血糖素(注射剂)', genericName: '高血糖素，生物合成高血糖素', icon: 'rx', brief: '1.治疗接受胰岛素治疗的糖尿病患者发生的严重低血糖反应。2.进行胃肠道检查时用于暂时抑制肠道蠕动。3.评估糖尿病患者的胰岛B细胞的最大分泌情况。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'calcium-steroid') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '鲑降钙素(注射剂，吸入剂)', genericName: '鲑降钙素', icon: 'rx', brief: '1.绝经后骨质疏松症以及老年性骨质疏松症。2.继发于乳腺癌、肺癌或肾癌、 骨髓瘤和其他恶性肿瘤骨转移所致的高钙血症。3.变形性骨炎。4.甲状旁腺功能亢进症、 缺乏活动或维生素D中毒。5.痛性神经营养不良症或Sudeck病。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '依降钙素(注射剂)', genericName: '依降钙素', icon: 'rx', brief: '骨质疏松症。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '帕立骨化醇(注射剂)', genericName: '帕立骨化醇', icon: 'rx', brief: '治疗接受血液透析的慢性肾功能衰竭患者的继发性甲状旁腺功能亢进。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '西那卡塞(片剂)', genericName: '西那卡塞', icon: 'rx', brief: '治疗慢性肾病维持性透析患者的继发性甲状旁腺功能亢进症。 【用法用量】口服成人初始剂量25mg,每日1次。可逐渐将剂量递增至75mg,每日1次。 如甲状旁腺功能亢进仍未得到纠正，可给予最大剂量为每日100mg。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'tetracyclines') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '多西环素(片剂,胶囊,注射剂)', genericName: '多西环素', icon: 'rx', brief: '用于立克次体病、支原体属感染、衣原体属感染、回归热、布鲁菌病、霍乱兔热病、鼠疫及软下疳的治疗，也可用于对青霉素类过敏患者的破伤风、气性坏疽、雅司、 梅毒、淋病和钩端螺旋体病以及放线菌属、李斯特菌感染及中、重度痤疮的辅助治疗。治疗布鲁菌病和鼠疫时需与氨基糖苷类联合应用。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '四环素(片剂,胶囊,软膏)', genericName: '四环素', icon: 'rx', brief: '1.立克次体病、支原体属感染、回归热、霍乱、鼠疫等疾病。2.可用于对青霉素类过敏的破伤风、气性坏疽、雅司、梅毒、淋病和钩端螺旋体病以及放线菌属、单核细胞增多性李斯特菌感染的患者。3.敏感革兰阳性菌、革兰阴性菌所致的皮肤表面感染。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '米诺环素(片剂、胶囊)', genericName: '米诺环素', icon: 'rx', brief: '用于治疗败血症、菌血症、浅表性化脓性感染、深部化脓性疾病、支气管炎、 支气管扩张、肺炎、肺部化脓症、痢疾、肠炎、感染性食物中毒、胆囊炎、腹膜炎、肾孟肾炎、尿道炎、膀胱炎、前列腺炎、宫内感染、淋病、中耳炎、梅毒等疾病。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '替加环素(注射剂)', genericName: '替加环素', icon: 'rx', brief: '18岁以上患者复杂性皮肤软组织感染、复杂性腹腔内感染及社区获得性细菌性肺炎。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'chloramphenicols') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '氯霉素(注射剂)', genericName: '氯霉素', icon: 'rx', brief: '1.伤寒、副伤寒，沙门菌属感染，耐氨苄西林的B型流感嗜血杆菌脑膜炎脑膜炎奈瑟菌脑膜炎、敏感的革兰阴性杆菌脑膜炎，对青霉素过敏患者的肺炎链球菌， 脑脓肿，严重厌氧菌感染，立克次体感染及无其他低毒性抗菌药可替代时治疗敏感细菌所致的各种严重感染。2.非特异性阴道炎。3.敏感细菌感染引起的外耳炎、急慢性中耳炎。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用']}
    ];
  } else if (categoryId === 'beta-lactamase-sensitive-penicillins') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '青霉素(注射剂)', genericName: '青霉素', icon: 'rx', brief: '敏感细菌所致各种感染，如脓肿、菌血症、肺炎、脑膜炎、心内膜炎、梅毒等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '苄星青霉素(注射剂)', genericName: '苄星青霉素', icon: 'rx', brief: '预防风湿热复发、控制链球菌感染的流行。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '普鲁卡因青霉素(注射剂)', genericName: '普鲁卡因青霉素', icon: 'rx', brief: '仅限于青霉素高度敏感病原体所致的轻、中度感染，如A组链球菌所致的扁桃体炎、猩红热、丹毒、肺炎链球菌肺炎、青霉素敏感金葡菌所致疖、痈以及奋森咽峡炎等。本品尚可用于治疗钩端螺旋体病、回归热和早期梅毒。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '青霉素V钾(片剂，胶囊，颗粒)', genericName: '青霉素V钾', icon: 'rx', brief: '青霉素敏感菌株所致的轻、中度感染，包括链球菌所致的扁桃体炎、咽喉炎、 猩红热、丹毒等；肺炎球菌所致的支气管炎、肺炎、中耳炎、鼻窦炎及敏感葡萄球菌所致的皮肤软组织感染等。也可用于螺旋体感染和作为风湿热复发和感染性心内膜炎的预防用药。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'broad-spectrum-penicillins') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '阿莫西林(片剂，胶囊，颗粒剂，干混悬剂)', genericName: '阿莫西林', icon: 'rx', brief: '敏感菌所致的上呼吸道感染、泌尿生殖道感染、皮肤软组织感染、下呼吸道感染、急性单纯性淋病、伤寒、伤寒带菌者、钩端螺旋体病，亦可与克拉霉素、兰索拉唑三联用药根除胃、十二指肠幽门螺杆菌，降低消化道溃疡复发率。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '氨苄西林(注射剂)', genericName: '氨苄西林', icon: 'rx', brief: '敏感致病菌所致的呼吸道感染、泌尿系统感染、消化道感染、耳鼻喉感染、皮肤和软组织感染、心内膜炎、脑膜炎、败血症及淋病等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '哌拉西林(注射剂)', genericName: '哌拉西林', icon: 'rx', brief: '敏感菌所致的败血症、上尿路及复杂性尿路感染、呼吸道感染、胆道感染、腹腔感染、盆腔感染以及皮肤、软组织感染等。本品与氨基糖苷类联合应用，可用于治疗有粒细胞减少症免疫缺陷患者的感染。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '阿洛西林(注射剂)', genericName: '阿洛西林', icon: 'rx', brief: '敏感菌所致的感染，包括败血症、脑膜炎、心内膜炎、化脓性胸膜炎、腹膜炎及下呼吸道、胃肠道、胆道、泌尿道、骨及软组织和生殖器官等感染，妇科、产科感染、 恶性外耳炎、烧伤、皮肤及手术感染等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '磺苄西林(注射剂)', genericName: '磺苄西林', icon: 'rx', brief: '敏感菌所致肺炎、尿路感染、复杂性皮肤软组织感染和败血症等。对本品敏感菌所致腹腔感染、盆腔感染宜与抗厌氧菌药联合应用。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-6`, name: '美洛西林(注射剂)', genericName: '美洛西林', icon: 'rx', brief: '敏感菌株所致的呼吸系统、泌尿系统、消化系统、妇科和生殖器官等感蒙，如股血症、化脓性脑膜炎、腹膜炎、骨髓炎、皮肤及软组织感染及眼、耳、鼻、五官感染。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'beta-lactamase-resistant-penicillins') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '苯唑西林(片剂，胶囊，注射剂)', genericName: '苯唑西林', icon: 'rx', brief: '用于抗青霉素葡萄球菌引起的肺炎和皮肤、软组织感染等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '氯唑西林(注射剂)', genericName: '氯唑西林', icon: 'rx', brief: '本品仅用于治疗产青霉素酶葡萄球菌感染，包括败血症、心内膜炎、肺炎和皮肤、软组织感染等。也可用于化脓性链球菌或肺炎球菌与耐青霉素葡萄球菌所致的混合感染。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'beta-lactamase-inhibitors') {
    mockDrugs = [
      { id: `drug-${categoryId}`, name: '舒巴坦(注射剂)', genericName: '舒巴坦', icon: 'rx', brief: '与青霉素类或头孢菌素类联用，治疗敏感菌所致的尿路感染、肺部感染、支气管感染、耳鼻喉科感染、腹腔和盆腔感染、胆道感染、败血症、皮肤软组织感染等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'first-generation-cephalosporins') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '头孢氨苄(片剂，胶囊，颗粒剂)', genericName: '头孢氨苄', icon: 'rx', brief: '敏感细菌所致的急性扁桃体炎、咽峡炎、中耳炎、鼻窦炎、支气管炎、肺炎等呼吸道感染、尿路感染及皮肤软组织感染等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '头孢拉定(片剂，胶囊，颗粒剂)', genericName: '头孢拉定', icon: 'rx', brief: '用于敏感菌所致的呼吸道、泌尿道、皮肤软组织等感染，如咽炎、中耳炎、尿路感染等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '头孢硫脒(注射剂)', genericName: '头孢硫脒', icon: 'rx', brief: '敏感菌所引起呼吸系统、肝胆系统、五官、尿路感染及心内膜炎、败血症。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '头孢羟氨苄(片剂，胶囊，颗粒剂)', genericName: '头孢羟氨苄', icon: 'rx', brief: '敏感细菌所致的尿路感染、皮肤软组织感染以及急性扁桃体炎、急性咽炎、中耳炎和肺部感染等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'second-generation-cephalosporins') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '头孢呋辛', genericName: '头孢呋辛', icon: 'rx', brief: '敏感菌所致的下列感染:呼吸系统感染、泌尿生殖系统感染、皮肤和软组织感染、由博氏疏螺旋体引起的莱姆病、急性无并发症的淋病(onecystitis)和子宫颈炎。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '头孢丙烯', genericName: '头孢丙烯', icon: 'rx', brief: '敏感菌所致的轻、中度感染:上呼吸道感染、肺炎链球菌、嗜血流感菌和卡他', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '头孢克洛(片剂，胶囊，颗粒剂，干混悬剂，缓释片，缓释胶囊)', genericName: '头孢克洛', icon: 'rx', brief: '治疗敏感菌株引起的中耳炎、下呼吸道感染、上呼吸道感染、尿道感染、皮肤和皮肤软组织感染、鼻窦炎、淋球菌性尿道炎。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '头孢美唑', genericName: '头孢美唑', icon: 'rx', brief: '敏感菌引起的败血症，急性支气管炎、肺炎、肺脓肿、脓胸、慢性呼吸道疾病继发感染，膀胱炎、肾盂肾炎，腹膜炎，胆囊炎、胆管炎，前庭大腺炎、子宫内感染、子官附件炎、子宫旁组织炎，颌骨周围蜂窝织炎。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '头孢米诺(注射剂)', genericName: '头孢米诺', icon: 'rx', brief: '敏感菌属引起的感染，如败血症、扁桃体炎、急性支气管炎、肺炎、肺脓肿、 慢性呼吸道病变继发感染及膀胱炎、肾盂肾炎、腹膜炎、胆囊炎、胆管炎、子官内感染、 子宫附件炎、子宫旁组织炎。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-6`, name: '头孢替安', genericName: '头孢替安', icon: 'rx', brief: '敏感菌属所致感染，如败血症、术后感染、烧伤感染、呼吸道感染等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-7`, name: '头孢西丁', genericName: '头孢西丁', icon: 'rx', brief: '敏感菌引起的下列感染:上下呼吸道感染，泌尿道感染，腹膜炎及其他腹腔内、 盆腔内感染，败血症，妇科感染，骨、关节软组织感染，心内膜炎。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'third-generation-cephalosporins') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '头孢曲松(注射剂)', genericName: '头孢曲松', icon: 'rx', brief: '敏感菌所致的感染:如脓毒血症；脑膜炎，播散性莱姆病(早、晚期)；腹部感染(腹膜炎、胆道及胃肠道感染)；骨关节、软组织、皮肤及伤口感染；免疫机制低下患者感染；肾脏及泌尿道感染，呼吸道感染，尤其是肺炎、耳鼻喉感染；生殖系统感染， 包括淋病；术前预防感染。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '头孢噻肟(注射剂)', genericName: '头孢噻肟', icon: 'rx', brief: '敏感细菌所致的肺炎及其他下呼吸道感染、尿路感染、脑膜炎、败血症、腹腔感染、盆腔感染、皮肤软组织感染、生殖道感染、骨和关节感染等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '拉氧头孢(注射剂)', genericName: '拉氧头孢', icon: 'rx', brief: '敏感菌引起的各种感染症，如败血症、脑膜炎、呼吸系统感染症、消化系统康染症、腹腔内感染症、泌尿系统及生殖系统感染症、皮肤及软组织感染、骨、关节感染及创伤感染。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '头孢地尼(片剂，胶囊)', genericName: '头孢地尼', icon: 'rx', brief: '敏感菌株所引起的咽喉炎、扁桃体炎、急性支气管炎、肺炎；中耳炎、鼻窦炎肾盂肾炎、膀胱炎、淋菌性尿道炎；附件炎、宫内感染、前庭大腺炎；乳腺炎、肛门周围脓肿、外伤或手术伤口的继发感染；毛囊炎、疖、疖肿、痈、传染性脓疱病、丹毒、蜂窝织炎、淋巴管炎、甲沟炎、皮下脓肿、粉瘤感染、慢性脓皮症；眼脸炎、睑腺炎、睑板腺炎。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '头孢克肟(片剂，胶囊，颗粒剂，干混悬剂)', genericName: '头孢克肟', icon: 'rx', brief: '敏感菌引起的慢性支气管炎急性发作、急性支气管炎并发细菌感染、支气管扩张合并感染、肺炎、肾盂肾炎、膀胱炎、淋球菌性尿道炎，急性胆道系统细菌性感染、猩红热、中耳炎、鼻窦炎。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-6`, name: '头孢哌酮+舒巴坦', genericName: '头孢哌酮+舒巴坦', icon: 'rx', brief: '敏感菌所致的呼吸道感染、泌尿道感染、腹膜炎、胆囊炎、胆管炎和其他腹腔内感染、败血症、脑膜炎、皮肤软组织感染、骨骼及关节感染、盆腔炎、子官内膜炎、淋病及其他生殖系统感染。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-7`, name: '头孢他啶', genericName: '头孢他啶', icon: 'rx', brief: '敏感革兰阴性菌所致的败血症、下呼吸道感染、腹腔和胆道感染、复杂性尿路感染和严重皮肤软组织感染等。对于由多种耐药革兰阴性杆菌引起的免疫缺陷者感染、医院内感染以及革兰阴性菌或铜绿假单胞菌所致中枢神经系统感染尤为适用。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-8`, name: '头孢唑肟(注射剂)', genericName: '头孢唑肟', icon: 'rx', brief: '敏感菌所致的下呼吸道感染、尿路感染、腹腔感染、盆腔感染、败血症、皮肤软组织感染、骨和关节感染、肺炎链球菌或流感嗜血杆菌所致脑膜炎和单纯性淋病。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'fourth-generation-cephalosporins') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '头孢吡肟(注射剂)', genericName: '头孢吡肟', icon: 'rx', brief: '敏感细菌引起的中至重度感染，包括下呼吸道感染、单纯性下尿路感染和复杂性尿路感染、非复杂性皮肤和皮肤软组织感染、复杂性腹腔内感染、妇产科感染、 败血症以及中性粒细胞减少伴发热患者的经验治疗。也可用于儿童细菌性脑脊髓膜炎。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '头孢匹罗', genericName: '头孢匹罗', icon: 'rx', brief: '呼吸道感染、合并上(肾孟肾炎)及下泌尿道感染、皮肤及软组织感染、中性纹细胞减少患者的感染、菌血症(败血症)。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'monobactams') {
    mockDrugs = [
      { id: `drug-${categoryId}`, name: '氨曲南', genericName: '氨曲南', icon: 'rx', brief: '敏感需氧革兰阴性菌所致的各种感染，如尿路感染、下呼吸道感染、败血症、 腹腔内感染、妇科感染、术后伤口及烧伤、溃疡等皮肤软组织感染等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'carbapenems-penems') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '比阿培南(注射剂)', genericName: '比阿培南', icon: 'rx', brief: '敏感细菌所引起的败血症、肺炎、肺脓肿、慢性呼吸道疾病引起的继发感染复杂性膀胱炎、肾盂肾炎、腹膜炎、子官旁结缔组织炎等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '厄他培南(注射剂)', genericName: '厄他培南', icon: 'rx', brief: '敏感菌株引起的下列中度至重度感染:继发性腹腔感染、复杂性皮肤及附属器感染、社区获得性肺炎、复杂性尿道感染、急性盆腔感染、菌血症。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '美罗培南(注射剂)', genericName: '美罗培南', icon: 'rx', brief: '敏感菌引起的下列感染:呼吸系统感染，腹内感染，泌尿、生殖系统感染，复杂性膀胱炎，子宫附件炎，子宫内感染，盆腔炎，子宫结缔组织炎，骨、关节及皮肤、软组织感染，眼及耳鼻喉感染及其他严重感染等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '[亚胺培南+西司他丁](注射剂)', genericName: '亚胺培南+西司他丁', icon: 'rx', brief: '敏感菌所致的各种感染，特别用于多种细菌联合感染和需氧菌及厌氧菌的混合感染，如腹膜炎、肝胆感染、腹腔内脓肿、阑尾炎、妇科感染、下呼吸道感染、皮肤和软组织感染、尿路感染、骨和关节感染以及败血症等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '法罗培南(片剂，胶囊)', genericName: '法罗培南', icon: 'rx', brief: '敏感菌所致泌尿系统感染，呼吸系统感染，子官附件炎、子官内感染、前庭大腺炎，浅表性皮肤感染症、深层皮肤感染症、痤疮，淋巴管炎、淋巴结炎、乳摩变、 脓肿、外伤、烫伤和手术创伤等继发性感染，泪囊炎、睑腺炎，睑板腺炎、用膜炎，外炎、中耳炎、鼻窦炎，牙周组织炎、牙周炎。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-6`, name: '磺胺嘧啶(片剂,混悬剂,注射剂)', genericName: '磺胺嘧啶', icon: 'rx', brief: '1.溶血性链球菌、脑膜炎球菌、肺炎球菌等感染。2.敏感脑膜炎奈瑟菌所致的脑膜炎。3.敏感菌所致的急性支气管炎、轻症肺炎、星形奴卡菌病、对氯喹耐药的恶性疟疾治疗的辅助用药、与乙胺嘧啶联合用药治疗鼠弓形虫引起的弓形虫病。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'sulfonamides') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '磺胺多辛(片剂)', genericName: '磺胺多辛', icon: 'rx', brief: '溶血性链球菌、肺炎球菌及志贺菌属等细菌感染，现已少用。本品与乙胺嘧啶联合可用于防治耐氯喹的恶性疟原虫所致的疟疾，也可用于疟疾的预防。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '复方磺胺甲唑(注射剂)', genericName: '复方磺胺甲唑', icon: 'rx', brief: '敏感菌株所致的路感染、2岁以上小儿急性中耳炎、成人慢性支气管炎急性发作、肠道感染、志贺菌感染、卡氏肺孢子虫肺炎、腹泻。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '小儿复方磺胺甲𫫇唑', genericName: '小儿复方磺胺甲𫫇唑', icon: 'rx', brief: '敏感菌株所致的尿路感染、2岁以上小儿急性中耳炎、呼吸道感染、肠道感卡氏肺孢子虫肺炎及腹泻。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '联磺甲氧苄啶(片剂，胶囊)', genericName: '联磺甲氧苄啶', icon: 'rx', brief: '敏感菌所致的尿路感染、肠道感染、成人慢性支气管炎急性发作、急性中耳炎等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'macrolides') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '乙酰螺旋霉素(注射剂)', genericName: '乙酰螺旋霉素', icon: 'rx', brief: '敏感菌引起的急性咽炎、急性扁桃体炎、鼻窦炎、中耳炎、急性支气管炎、慢性支气管炎急性发作、肺炎、尿道炎、宫颈炎、皮肤软组织感染。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '地红霉素(片剂，胶囊)', genericName: '地红霉素', icon: 'rx', brief: '12岁以上患者敏感菌引起的慢性支气管炎急性发作、急性支气管炎、社区获得性肺炎、鼻咽炎和扁桃体炎、单纯性皮肤和软组织感染。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '红霉素(片剂，胶囊，注射剂)', genericName: '红霉素', icon: 'rx', brief: '青霉素过敏患者治疗溶血性链球菌，肺炎链球菌所致的急性扁桃体炎、急性咽炎、鼻窦炎，溶血性链球菌所致猩红热、蜂窝织炎，白喉及白喉带菌者，气性坏疽、炭疽、 破伤风，放线菌病，梅毒，李斯特菌病等的替代治疗，敏感菌所致的军团病、肺炎、泌尿生殖系感染、结膜炎、口腔感染、肠炎和百日咳的治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '琥乙红霉素(片剂，胶囊，颗粒剂)', genericName: '琥乙红霉素', icon: 'rx', brief: '青霉素过敏患者治疗下列感染的替代用药:急性扁桃体炎、急性咽炎、鼻窦炎、 猩红热、蜂窝织炎，白喉及白喉带菌者，气性坏疽、炭疽、破伤风，放线菌病，梅毒，李斯特菌病等。也可用于敏感菌所致的军团病，肺炎，泌尿生殖系感染，淋病奈瑟菌感染， 口腔感染，肠炎，百日咳，风湿热复发、感染性心内膜炎及口腔、上呼吸道医疗操作时的预防用药。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '克拉霉素(片剂，胶囊，颗粒剂)', genericName: '克拉霉素', icon: 'rx', brief: '敏感菌所引起的鼻咽感染、下呼吸道感染、皮肤软组织感染、急性中耳炎、肺炎、尿道炎及宫颈炎、军团菌感染等，或与其他药物联合用于鸟分枝杆菌感染、HP感染的治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-6`, name: '罗红霉素(片剂，胶囊)', genericName: '罗红霉素', icon: 'rx', brief: '敏感菌所致的咽炎及扁桃体炎、鼻窦炎、中耳炎、急性支气管炎、慢性支气管炎急性发作、肺炎、尿道炎和宫颈炎及皮肤软组织感染。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-7`, name: '乙酰螺旋霉素(片剂，胶囊)', genericName: '乙酰螺旋霉素', icon: 'rx', brief: '敏感菌所致的轻、中度感染，如咽炎、扁桃体炎、鼻窦炎、中耳炎、牙周炎、 急性支气管炎、慢性支气管炎急性发作、肺炎、非淋菌性尿道炎、皮肤软组织感染，亦可用于隐孢子虫病或作为治疗妊娠期妇女弓形体病的选用药物。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'lincosamides') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '克林霉素(片剂，胶囊，注射剂)', genericName: '克林霉素', icon: 'rx', brief: '由链球菌属、葡萄球菌属及厌氧菌等敏感菌株所致的感染，如中耳炎、鼻窦炎、化脓性扁桃体炎、肺炎；皮肤软组织感染；在治疗骨和关节感染、腹腔感染、盆腔感染、陈胸、肺脓肿、骨髓炎、败血症等，可根据情况单用或与其他抗菌药联合应用。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '克林霉素磷酸酯(片剂，胶囊，注射剂)', genericName: '克林霉素磷酸酯', icon: 'rx', brief: '治疗由敏感细菌(如厌氧菌与葡萄球菌、链球菌、肺炎球菌等)引起的感染: 呼吸道感染；泌尿系统感染；五官感染及皮肤软组织感染等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '克林霉素棕榈酸酯(分散片,于混悬剂,颗粒剂)', genericName: '克林霉素棕榈酸酯', icon: 'rx', brief: '革兰阳性菌引起的扁桃体炎、化脓性中耳炎、鼻窦炎等，急性支气管炎、慢性支气管炎急性发作、肺炎、肺脓肿和支气管扩张合并感染等，皮肤和软组织感染，泌尿系统感染及骨髓炎、败血症、腹膜炎和口腔感染等；还可用于厌氧菌引起的各种感染性疾病。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '林可霉素(片剂,胶囊,注射剂)', genericName: '林可霉素', icon: 'rx', brief: '敏感葡萄球菌属、链球菌属、肺炎链球菌及厌氧菌所致的呼吸道感染、皮肤软组织感染、女性生殖道感染和盆腔感染及腹腔感染等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'aminoglycosides') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '链霉素(注射剂)', genericName: '链霉素', icon: 'rx', brief: '1.与其他抗结核药联合用于结核分枝杆菌所致各种结核病的初治病例，或其他敏感分枝杆菌感染；治疗土拉菌病，或与其他抗菌药物联合用于治疗鼠疫、腹股沟肉芽肿、布鲁菌病、鼠咬热等；与青霉素或氨苄西林联合治疗草绿色链球菌或肠球菌所致的心内膜炎。基糖苷类过敏的患者禁用。2.对一种氨基糖苷类过敏的患者可能对其他氨基糖苷类也过敏。3.疗程中应定期检查尿常规和肾功能，以防止出现严重肾毒性反应；注意听力检查。4.有条件时应监测血药浓度，尤其对新生儿、年老和肾功能减退患者。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '阿米卡星(注射剂)', genericName: '阿米卡星', icon: 'rx', brief: '用于革兰阴性菌及耐药菌感染，如败血症、呼吸道感染、腹腔感染等', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '阿米卡星', genericName: '阿米卡星', icon: 'rx', brief: '敏感菌所致严重感染，如菌血症或败血症、细菌性心内膜炎、下呼吸道感染、 骨关节感染、胆道感染、腹腔感染、复杂性尿路感染、皮肤软组织感染等。由于本品对多数氨基糖苷类钝化酶稳定，故尤其适用于革兰阴性杆菌对卡那霉素、庆大霉素或妥布霉素耐药菌株所致的严重感染。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '庆大霉素', genericName: '庆大霉素', icon: 'rx', brief: '用于敏感菌引起的痢疾、肠炎等肠道感染性疾病，也可用于术前清洗肠腔等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '奈替米星', genericName: '奈替米星', icon: 'rx', brief: '敏感菌所致严重感染:新生儿脓毒症、败血症、中枢神经系统感染、尿路生殖系统感染、呼吸道感染、胃肠道感染、腹膜炎、胆道感染、皮肤或骨骼感染、中耳炎、鼻窦炎、软组织感染、李斯特菌病等。亦可与其他抗菌药物联合用于治疗葡萄球菌感染。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-6`, name: '妥布霉素', genericName: '妥布霉素', icon: 'rx', brief: '敏感菌所致的新生儿脓毒症、败血症、中枢神经系统感染、泌尿生殖系统感染、 肺部感染、胆道感染、腹腔感染及腹膜炎、骨骼感染、烧伤、皮肤软组织感染、急性与慢性中耳炎、鼻窦炎等，或与其他抗菌药物联合用于葡萄球菌感染。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-7`, name: '依替米星(注射剂)', genericName: '依替米星', icon: 'rx', brief: '敏感菌所致的呼吸道感染、肾脏和泌尿生殖系统感染、皮肤软组织等多种感染。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-8`, name: '异帕米星(注射剂)', genericName: '异帕米星', icon: 'rx', brief: '敏感菌所致的外伤或烧伤创口感染、肺炎、支气管炎、肾盂肾炎、膀胱炎、腹膜炎及败血症等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'quinolones') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '环丙沙星(片剂,胶囊,注射剂,氯化钠注射液 葡萄糖注射液)', genericName: '环丙沙星', icon: 'rx', brief: '敏感菌引起的泌尿生殖系统感染、呼吸道感染、胃肠道感染、伤寒、骨和关节感染、皮肤软组织感染、败血症等全身感染。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '诺氟沙星(片剂，胶囊)', genericName: '诺氟沙星', icon: 'rx', brief: '用于敏感菌所致的尿路感染、淋病、前列腺炎、肠道感染和伤寒及其他沙门菌感染。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '氧氟沙星(片剂，胶囊，注射剂)', genericName: '氧氟沙星', icon: 'rx', brief: '敏感菌引起的泌尿生殖系统感染、呼吸道感染、胃肠道感染、伤寒、骨和关节感染、皮肤软组织感染、败血症等全身感染。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '左氧氟沙星', genericName: '左氧氟沙星', icon: 'rx', brief: '敏感菌引起的泌尿生殖系统感染、呼吸道感染、胃肠道感染、伤寒、骨和关节感染、皮肤软组织感染、败血症等全身感染。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '氟罗沙星(注射剂)', genericName: '氟罗沙星', icon: 'rx', brief: '敏感菌引起的呼吸系统感染、泌尿生殖系统感染、消化系统感染、皮肤软组织感染、骨感染、腹腔感染及盆腔感染等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-6`, name: '吉米沙星(片剂)', genericName: '吉米沙星', icon: 'rx', brief: '敏感菌株引起的慢性支气管炎急性发作、社区获得性肺炎、急性鼻窦炎等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-7`, name: '洛美沙星(片剂，胶囊，注射剂)', genericName: '洛美沙星', icon: 'rx', brief: '敏感细菌引起的呼吸道感染，泌尿生殖系统感染，腹腔胆道、肠道、伤寒等感染，皮肤软组织感染及副鼻窦炎、中耳炎、眼睑炎等感染。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-8`, name: '莫西沙星(片剂，注射剂，氯化钠注射液)', genericName: '莫西沙星', icon: 'rx', brief: '上呼吸道和下呼吸道感染，如急性窦炎、慢性支气管炎急性发作、社区获得性肺炎，皮肤和软组织感染。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-9`, name: '吡哌酸(片剂，胶囊)', genericName: '吡哌酸', icon: 'rx', brief: '敏感革兰阴性杆菌所致的尿路感染、细菌性肠道感染。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-10`, name: '万古霉素(注射剂)', genericName: '万古霉素', icon: 'rx', brief: 'MRSA及其他细菌所致的感染:败血症、感染性心内膜炎、骨髓炎、关节炎、灼伤、手术创伤等浅表性继发感染、肺炎、肺脓肿、脓胸、腹膜炎、脑膜炎。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-11`, name: '去甲万古霉素(注射剂)', genericName: '去甲万古霉素', icon: 'rx', brief: '1.MRSA所致的系统感染和难辨梭状芽孢杆菌所致的肠道感染和系统感染。2.青霉素过敏者不能采用青霉素类或头孢菌素类，或经上述抗生素治疗无效的严重葡萄球菌感染患者。3.对青霉素过敏者的肠球菌心内膜炎、棒状杆菌属心内膜炎。4.对青霉素过敏与青霉素不过敏的血液透析患者发生葡萄球菌属所致动、静脉分流感染。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-12`, name: '替考拉宁(注射剂)', genericName: '替考拉宁', icon: 'rx', brief: '各种严重的革兰阳性菌感染，还可用于治疗皮肤和软组织感染、泌尿道感染、 呼吸道感染、骨和关节感染、败血症、心内膜炎及持续不卧床腹膜透析相关性腹膜炎。在骨科手术具有革兰阳性菌感染的高危因素时，本品也可作预防用。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'polymyxins') {
    mockDrugs = [
      { id: `drug-${categoryId}`, name: '多粘菌素(注射剂)', genericName: '多粘菌素', icon: 'rx', brief: '铜绿假单胞菌及其他假单胞菌引起的创面、尿路以及眼、耳、气管等部位感染也可用于败血症、腹膜炎。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'imidazole-derivatives') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '甲硝唑(片剂,胶囊注射剂,氯化钠注射液 葡萄糖注射液)', genericName: '甲硝唑', icon: 'rx', brief: '各种厌氧菌感染，也可作为某些污染或可能污染手术的预防用药:治疗阴道滴虫病；治疗肠道及肠外阿米巴病；治疗小袋虫病、皮肤利曼病、麦地那龙线虫病。蓝氏贾第鞭毛虫病等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '奥硝唑(注射剂，氯化钠注射液，葡萄糖注射液)', genericName: '奥硝唑', icon: 'rx', brief: '腹部感染、盆腔感染、口腔感染、外科感染、败血症、菌血症等严重厌氧菌感染；消化系统严重阿米巴病，如阿米巴痢疾、阿米巴肝脓肿等；手术前预防感染和手术后厌氧菌感染的治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '左奥硝唑氯化钠(氯化钠注射液)', genericName: '左奥硝唑氯化钠', icon: 'rx', brief: '敏感厌氧菌所引起的腹部感染、盆腔感染、口腔感染、外科感染、脑部感染、败血症、菌血症等严重厌氧菌感染等；手术前预防感染和手术后厌氧菌感染的治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'nitrofurantoin-derivatives') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '呋喃妥因(片剂，胶囊)', genericName: '呋喃妥因', icon: 'rx', brief: '敏感细菌所致的急性单纯性下尿路感染，也可用于尿路感染的预防。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '呋喃唑酮(片剂)', genericName: '呋喃唑酮', icon: 'rx', brief: '敏感菌所致的细菌性痢疾、肠炎、霍乱，也可以用于伤寒、副伤寒、贾第鞭毛虫病、滴虫病等。与制酸剂等药物合用可治疗HP所致的胃窦炎。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'imidazole-derivatives') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '夫西地酸(注射剂)', genericName: '夫西地酸', icon: 'rx', brief: '各种敏感细菌尤其是葡萄球菌引起的各种感染，如骨髓炎、血症、心内膜炎反复感染的囊性纤维化、肺炎、皮肤及软组织感染，外科及创伤性感染等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '磷霉素(片剂,胶囊,散剂,注射剂)', genericName: '磷霉素', icon: 'rx', brief: '敏感菌所致的呼吸道感染、尿路感染、皮肤软组织感染等。也可与其他抗生素联合应用治疗由敏感菌所致重症感染如败血症、腹膜炎、骨髓炎等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '鱼腥草素', genericName: '鱼腥草素', icon: 'rx', brief: '1.治疗慢性支气管炎及其他上呼吸道感染性疾病等。2.附件炎、盆腔炎、慢性颈炎等妇科各类炎症。3.子官颈糜烂。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '达托霉素(注射剂)', genericName: '达托霉素', icon: 'rx', brief: '金黄色葡萄球菌导致的伴发右侧感染性心内膜炎的血流感染(菌血症)。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '大观霉素(注射剂)', genericName: '大观霉素', icon: 'rx', brief: '淋病奈瑟菌所致尿道炎、前列腺炎、官颈炎和直肠感染的二线用药，主要用于对青霉素、四环素等耐药菌株引起的感染。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-6`, name: '大蒜素(胶囊剂，肠溶胶丸，注射剂)', genericName: '大蒜素', icon: 'rx', brief: '深部真菌和细菌感染，防治急慢性菌痢和肠炎，百日咳，肺部和消化道的真菌感染，白色念珠菌菌血症，隐球菌性脑膜炎，肺结核等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-7`, name: '黏菌素', genericName: '黏菌素', icon: 'rx', brief: '肠道手术前准备或用于大肠埃希菌性肠炎和对其他药物耐药的菌痢。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-8`, name: '利奈唑胺(片剂，注射剂)', genericName: '利奈唑胺', icon: 'rx', brief: '耐万古霉素肠球菌感染、肺炎及并发的皮肤软组织感染及无并发的皮肤软组织感染。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-9`, name: '青霉素皮试剂(注射剂)', genericName: '青霉素皮试剂', icon: 'rx', brief: '青霉素皮内敏感试验。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'antifungals') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '两性霉素B(注射剂)', genericName: '两性霉素B', icon: 'rx', brief: '1.敏感真菌所致的深部真菌感染且病情呈进行性发展者，如败血症、心内膜炎脑膜炎、腹腔感染、肺部感染、尿路感染和眼内炎等。2.阴道真菌感染。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '两性霉素B脂质体(注射剂)', genericName: '两性霉素B', icon: 'rx', brief: '患有深部真菌感染的患者，因肾损伤或药物毒性而不能使用有效剂量的两性霉素B患者或已经接受过两性霉素B治疗无效的患者。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '氟康唑(片剂,胶囊,颗粒剂,注射剂)', genericName: '氟康唑', icon: 'rx', brief: '1.比较严重的念珠菌病、隐球菌病及球孢子菌病。2.预防接受化疗、放疗和免疫抑制治疗患者的念珠菌感染及替代伊曲康唑治疗芽生菌病和组织胞浆菌病。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '伏立康唑(片剂，胶囊，干混悬剂，注射剂)', genericName: '伏立康唑', icon: 'rx', brief: '治疗侵袭性曲霉病、非中性粒细胞减少患者中的念珠菌血症、对氟康唑耐药的念珠菌引起的严重侵袭性感染、由足放线病菌属和镰刀菌属引起的严重感染。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '伊曲康唑(胶囊，分散片，颗粒剂，口服液，注射剂)', genericName: '伊曲康唑', icon: 'rx', brief: '1.疑为真菌感染的中性粒细胞减少伴发热患者的经验性治疗。2.曲霉病、念珠菌病、隐球菌病、组织胞浆菌病。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-6`, name: '氟胞嘧啶(片剂，注射剂)', genericName: '氟胞嘧啶', icon: 'rx', brief: '念珠菌属心内膜炎、隐球菌属脑膜炎、念珠菌属或隐球菌属真菌败血症、肺部感染和尿路感染。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-7`, name: '卡泊芬净(注射剂)', genericName: '卡泊芬净', icon: 'rx', brief: '成人患者和3个月及以上儿童患者经验性治疗中性粒细胞减少、伴发热病人的可疑真菌感染及对其他治疗无效或不能耐受的侵袭性曲霉菌病。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-8`, name: '米卡芬净(注射剂)', genericName: '米卡芬净', icon: 'rx', brief: '由曲霉菌和念珠菌引起的下列感染:真菌血症、呼吸道真菌病、胃肠道真菌病。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'antituberculosis') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '利福平(片剂，胶囊，胶丸，软胶囊，注射剂)', genericName: '利福平', icon: 'rx', brief: '1.治疗各种类型结核，包括初治、进展期、慢性及耐药病例。2.治疗难治性团菌属及重症耐甲氧西林葡萄球菌感染。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '利福喷丁(胶囊，分散片)', genericName: '利福喷丁', icon: 'rx', brief: '1.与其他抗结核药联合用于各种结核病的初治与复治。2.非结核分枝杆菌感染的治疗。3.与其他抗麻风药联合用于麻风治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '利福布汀(胶囊)', genericName: '利福布汀', icon: 'rx', brief: '艾滋病患者鸟分枝杆菌感染综合征，肺炎，慢性抗药性肺结核。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '利福霉素(注射剂)', genericName: '利福霉素', icon: 'rx', brief: '结核分枝杆菌感染的疾病和重症耐甲氧西林金葡菌、表葡菌以及难治性军团菌感染的联合治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '环丝氨酸(胶囊)', genericName: '环丝氨酸', icon: 'rx', brief: '对本品敏感的活动性结核病，但需与其他有效抗结核药联用。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-6`, name: '卷曲霉素(注射剂)', genericName: '卷曲霉素', icon: 'rx', brief: '肺结核病的二线治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-7`, name: '对氨基水杨酸钠(片剂，注射剂)', genericName: '对氨基水杨酸钠', icon: 'rx', brief: '结核分枝杆菌所致的肺及肺外结核病，静脉滴注可用于治疗结核性脑膜炎及急性播散性结核病。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-8`, name: '异烟肼(片剂，注射剂)', genericName: '异烟肼', icon: 'rx', brief: '各种类型结核病及部分非结核分枝杆菌病的治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-9`, name: '帕司烟肼，对氨基水杨酸异烟肼(片剂，胶囊)', genericName: '帕司烟肼，对氨基水杨酸异烟肼', icon: 'rx', brief: '各型肺结核、支气管内膜结核及肺外结核。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-10`, name: '丙硫异烟胺(片剂)', genericName: '丙硫异烟胺', icon: 'rx', brief: '结核病经一线药物治疗无效者。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-11`, name: '吡嗪酰胺(片剂，胶囊)', genericName: '吡嗪酰胺', icon: 'rx', brief: '与其他抗结核药联合用于治疗结核病。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-12`, name: '乙胺丁醇(片剂，胶囊)', genericName: '乙胺丁醇', icon: 'rx', brief: '1.与其他抗结核药联合治疗结核分枝杆菌所致的肺结核。2.结核性脑膜炎及非典型分枝杆菌感染。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-13`, name: '乙胺吡嗪利福异烟(片剂)', genericName: '乙胺吡嗪利福异烟', icon: 'rx', brief: '用于成人各类结核病强化期治疗，需遵医嘱。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-14`, name: '乙胺利福异烟(片剂)', genericName: '乙胺利福异烟', icon: 'rx', brief: '成人结核病复治痰菌涂片阳性患者继续期治疗，需遵医嘱，监测肝肾功能及视力。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-15`, name: '异福(片剂，胶囊)', genericName: '异福', icon: 'rx', brief: '结核病的初治和非多重性耐药的结核病患者的4个月维持期治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-16`, name: '异福酰胺(片剂，胶囊)', genericName: '异福酰胺', icon: 'rx', brief: '结核病短程化疗的强化期。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'antileprosy') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '氨苯砜', genericName: '氨苯砜', icon: 'rx', brief: '1.麻风分枝杆菌引起的各种类型麻风和疱疹样皮炎。2.脓疱性皮肤病、类天府疮、坏死性脓皮病、复发性多软骨炎、环形肉芽肿、系统性红斑狼疮的某些皮肤病变、放线菌性足菌肿、聚合型痤疮、银屑病、带状疱疹的治疗。3.与甲氧苄啶联合用于治疗卡肺孢子虫感染。4.与乙胺嘧啶联合用于预防氯喹耐药性疟疾，与乙胺嘧啶和氯喹联合用于预防间日疟。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '氯法齐明(软胶囊)', genericName: '氯法齐明', icon: 'rx', brief: '1.瘤型麻风。2.联合用于耐砜类药物菌株所致的感染。3.伴红斑结节性麻风反应和其他药物引起的急性麻风反应。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'antivirals') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '阿昔洛韦(片剂,胶囊,颗粒剂,注射剂)', genericName: '阿昔洛韦', icon: 'rx', brief: '带状疱疹病毒、单纯疱疹病毒引起的皮肤和黏膜感染。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '伐昔洛韦(片剂，胶囊)', genericName: '伐昔洛韦', icon: 'rx', brief: '水痘带状疱疹及I型、I型单纯疱疹病毒感染，包括初发和复发的生殖器疱疹病毒感染。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '泛昔洛韦(片剂，胶囊)', genericName: '泛昔洛韦', icon: 'rx', brief: '带状疱疹和原发性生殖器疱疹。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '更昔洛韦(片剂，胶囊，注射剂)', genericName: '更昔洛韦', icon: 'rx', brief: '1.预防可能发生于有巨细胞病毒感染风险的器官移植受者的巨细胞病毒病。2.治疗免疫功能缺陷患者发生的巨细胞病毒视网膜炎。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '利巴韦林(片剂，胶囊，颗粒剂，注射剂)', genericName: '利巴韦林', icon: 'rx', brief: '1.呼吸道合胞病毒引起的病毒性肺炎与支气管炎。2.皮肤疱疹病毒感染。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-6`, name: '金刚乙胺(片剂，颗粒剂，口服溶液，糖浆)', genericName: '金刚乙胺', icon: 'rx', brief: '预防和治疗A型流感病毒感染。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-7`, name: '膦甲酸钠(注射剂，氯化钠注射液，葡萄糖注射液)', genericName: '膦甲酸钠', icon: 'rx', brief: '1.艾滋病患者巨细胞病毒性视网膜炎。2.免疫功能损害患者耐阿昔洛韦单纯疱疹毒性皮肤黏膜感染。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-8`, name: '奥司他韦(胶囊，颗粒剂)', genericName: '奥司他韦', icon: 'rx', brief: '1.成人和1岁及以上儿童的甲型和乙型流感治疗。2.成人和13岁及以上青少年的甲型和乙型流感的预防。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-9`, name: '帕拉米韦(注射剂)', genericName: '帕拉米韦', icon: 'rx', brief: '甲型或乙型流行性感冒。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-10`, name: '阿德福韦酯(片剂、胶囊)', genericName: '阿德福韦酯', icon: 'rx', brief: '有乙型肝炎病毒活动复制证据，并伴有血清氨基酸转移酶持续升高或肝脏组织学活动性病变的肝功能代偿的成年慢性乙型肝炎患者。用法用量】口服成人每日1次，每次10mg,饭前或饭后口服均可。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-11`, name: '恩替卡韦(片剂，胶囊)', genericName: '恩替卡韦', icon: 'rx', brief: '病毒复制活跃，ALT持续升高或肝脏组织学显示有活动性病变的慢性成人乙型肝炎的治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-12`, name: '拉米夫定(片剂，胶囊)', genericName: '拉米夫定', icon: 'rx', brief: '乙型肝炎病毒复制的慢性乙型肝炎。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-13`, name: '替比夫定(片剂)', genericName: '替比夫定', icon: 'rx', brief: '慢性乙型肝炎成人患者。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'antiaids') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '恩夫韦肽(注射剂)', genericName: '恩夫韦肽', icon: 'rx', brief: '与其他抗逆转录病毒药物联合，用于治疗HIV-1感染的患者。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '恩曲他滨(片剂，胶囊)', genericName: '恩曲他滨', icon: 'rx', brief: '1.与其他抗病毒药物合用于成人HIV-1感染的治疗。2.慢性乙型肝炎治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '齐多夫定(口服液，注射剂)', genericName: '齐多夫定', icon: 'rx', brief: '与其他抗逆转录病毒药物联合使用，治疗HIV感染。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '司他夫定(散剂)', genericName: '司他夫定', icon: 'rx', brief: '与其他抗病毒药物联合使用，用于治疗I型HIV感染。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '利匹韦林(片剂)', genericName: '利匹韦林', icon: 'rx', brief: '与其他抗逆转录病毒药物联用治疗HIV-1感染。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-6`, name: '[恩曲他滨替+诺福韦](片剂)', genericName: '恩曲他滨替+诺福韦', icon: 'rx', brief: '与其他抗逆转录病毒药物联用，治疗成人和12岁及以上儿童的HIV-1感染。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-7`, name: '替诺福韦二吡呋酯(片剂，胶囊)', genericName: '替诺福韦二吡呋酯', icon: 'rx', brief: '1.与其他抗逆转录病毒药物联用，治疗成人HIV-1感染。2.慢性乙肝成人和≥12岁的儿童患者。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-8`, name: '[齐多夫定+拉米夫定](片剂)', genericName: '齐多夫定+拉米夫定', icon: 'rx', brief: 'HIV感染的成人及12岁以上儿童。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'immune-serum') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '白喉抗毒素(注射剂)', genericName: '白喉抗毒素', icon: 'rx', brief: '用于预防和治疗白喉。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '多价气性坏疽抗毒素(注射剂)', genericName: '多价气性坏疽抗毒素', icon: 'rx', brief: '预防及治疗气性坏疽。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '抗狂犬病血清(注射剂)', genericName: '抗狂犬病血清', icon: 'rx', brief: '配合狂犬病疫苗对被疯动物严重咬伤者预防注射。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '抗蝮蛇毒血清(注射剂)', genericName: '抗蝮蛇毒血清', icon: 'rx', brief: '用于蝮蛇、竹叶青蛇、龟壳花蛇等蝮蛇科毒蛇咬伤。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '抗五步蛇毒血清(注射剂)', genericName: '抗五步蛇毒血清', icon: 'rx', brief: '五步蛇及蝮蛇科蛇咬伤。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-6`, name: '抗银环蛇毒血清(注射剂)', genericName: '抗银环蛇毒血清', icon: 'rx', brief: '银环蛇咬伤。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-7`, name: '破伤风抗毒素(注射剂)', genericName: '破伤风抗毒素', icon: 'rx', brief: '用于预防和治疗破伤风。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-8`, name: '肉毒抗毒素(注射剂)', genericName: '肉毒抗毒素', icon: 'rx', brief: '预防及治疗肉毒中毒', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-9`, name: 'A型肉毒毒素(注射剂)', genericName: 'A型肉毒毒素', icon: 'rx', brief: '1.眼脸痉挛、面肌痉挛及相关局灶性肌张力障碍。2.暂时改善65发及以下成人因皱眉肌或降眉间肌活动引起的中度至重度皱眉纹。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'immunoglobulin') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '人免疫球蛋白(注射剂)', genericName: '人免疫球蛋白', icon: 'rx', brief: '预防麻疹和传染性肝炎。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '破伤风人免疫球蛋白(注射剂)', genericName: '破伤风人免疫球蛋白', icon: 'rx', brief: '预防和治疗破伤风，尤其用于对破伤风抗毒素有过敏反应者。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '马破伤风免疫球蛋白(注射剂)', genericName: '马破伤风免疫球蛋白', icon: 'rx', brief: '预防和治疗破伤风梭菌感染的短期被动免疫。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '狂犬病人免疫球蛋白(注射剂)', genericName: '狂犬病人免疫球蛋白', icon: 'rx', brief: '被狂犬或其他疯动物咬伤、抓伤患者的被动免疫。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'vaccine') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '炭疽活疫苗(注射剂)', genericName: '炭疽活疫苗', icon: 'rx', brief: '用于治疗炭疽病人和有炭疽感染危险者。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '人用狂犬病疫苗(注射剂)', genericName: '人用狂犬病疫苗', icon: 'rx', brief: '预防狂犬病。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'alkylating-agents') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '氮芥(注射剂)', genericName: '氮芥', icon: 'rx', brief: '用于恶性淋巴瘤，尤其是霍奇金病的治疗，腔内用药对控制癌性胸腔、心包腔及腹腔积液有较好疗效。外用治疗皮肤蕈样肉芽肿、白癜风。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '环磷酰胺(片剂，注射剂)', genericName: '环磷酰胺', icon: 'rx', brief: '1.白血病:急性或慢性淋巴细胞性和髓性白血病。2.恶性淋巴瘤:霍奇金病、 非霍奇金病、浆细胞瘤。3.转移性和非转移性的恶性实体瘤；卵巢癌、睾丸癌、乳腺癌小细胞肺癌、成神经细胞瘤、Ewings肉瘤。4.进行性自身免疫性疾病:类风湿性关节炎、 系统性红斑狼疮、硬皮病、全身性脉管炎、某些类型的肾小球肾炎、重症肌无力、自身免疫性溶血性贫血、冷凝集素病。5.器官移植时的免疫抑制治疗。6.儿童横纹肌肉瘤及骨肉瘤。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '苯丁酸氮芥(片剂)', genericName: '苯丁酸氮芥', icon: 'rx', brief: '用于霍奇金病、数种非霍奇金淋巴瘤、慢性淋巴细胞性白血病、瓦尔登斯特伦巨球蛋白血症、晚期卵巢腺癌。本品对于部分乳腺癌病人也有明显疗效。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '美法仑(片剂)', genericName: '美法仑', icon: 'rx', brief: '用于治疗多发性骨髓瘤及晚期卵巢腺癌，对于部分晚期乳腺癌病人有显著疗效。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '硝卡芥(注射剂)', genericName: '硝卡芥', icon: 'rx', brief: '用于癌性胸，腹水；恶性淋巴瘤；肺癌；精原细胞瘤；多发骨髓瘤；鼻咽癌及食管癌。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-6`, name: '异环磷酰胺(注射剂)', genericName: '异环磷酰胺', icon: 'rx', brief: '用于睾丸肿瘤、宫颈癌、乳腺癌、非小细胞肺癌、小细胞肺癌、软组织肉瘤尤文肉瘤、非霍奇金淋巴瘤、霍奇金淋巴瘤。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-7`, name: '白消安(片剂,注射剂)', genericName: '白消安', icon: 'rx', brief: '用于治疗慢性粒细胞白血病及真性红细胞增多症、骨髓纤维化等。联合环磷酰胺，作为慢性髓性白血病同种异体的造血祖细胞移植前的预处理方案。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-8`, name: '司莫司汀(胶囊)', genericName: '司莫司汀', icon: 'rx', brief: '用于脑原发肿瘤及转移瘤、恶性淋巴瘤、胃癌、大肠癌、黑色素瘤。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-9`, name: '福莫司汀(注射剂)', genericName: '福莫司汀', icon: 'rx', brief: '用于原发性恶性脑肿瘤和播散性恶性黑色素瘤(包括脑内部位)。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-10`, name: '卡莫司汀(注射剂)', genericName: '卡莫司汀', icon: 'rx', brief: '对脑瘤、脑转移瘤和脑膜白血病有效，对恶性淋巴瘤、多发性骨髓瘤，与其他药物合用对恶性黑色素瘤有效。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-11`, name: '洛莫司汀(胶囊)', genericName: '洛莫司汀', icon: 'rx', brief: '用于脑部原发肿瘤及继发性肿瘤；治疗实体瘤，如联合用药治疗胃癌、直肠癌及支气管肺癌、恶性淋巴瘤等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-12`, name: '尼莫司汀(注射剂)', genericName: '尼莫司汀', icon: 'rx', brief: '用于脑肿瘤、消化道癌、肺癌、恶性淋巴瘤、慢性白血病。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-13`, name: '塞替派(注射剂)', genericName: '塞替派', icon: 'rx', brief: '用于乳腺癌、卵巢癌、癌性体腔积液的腔内注射以及膀胱癌的局部灌注等，也可用于胃肠道肿瘤等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-14`, name: '达卡巴嗪(注射剂)', genericName: '达卡巴嗪', icon: 'rx', brief: '恶性黑色素瘤、霍奇金淋巴瘤、小细胞肺癌及软组织肉瘤等，需遵医嘱使用并监测不良反应。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-15`, name: '替莫唑胺(胶囊)', genericName: '替莫唑胺', icon: 'rx', brief: '用于多形性胶质母细胞瘤或间变性星形细胞瘤。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'antimetabolites') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '甲氨蝶呤(片剂,注射剂)', genericName: '甲氨蝶呤', icon: 'rx', brief: '1.乳腺癌、妊娠性绒毛膜癌、恶性葡萄胎或葡萄胎。2.急性白血病、Burkits淋巴瘤、晚期淋巴肉瘤和晚期蕈样肉芽肿。3.治疗脑膜转移癌。4.成骨肉瘤、急性白血病、支气管肺癌或头颈部表皮癌。5.银屑病化疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '培美曲塞(注射剂)', genericName: '培美曲塞', icon: 'rx', brief: '联合顺铂用于治疗无法手术的恶性胸膜间皮瘤。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '巯嘌呤(片剂)', genericName: '巯嘌呤', icon: 'rx', brief: '用于绒毛膜上皮癌，恶性葡萄胎，急性淋巴细胞白血病及急性非淋巴细胞白血病，慢性粒细胞白血病的急变期。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '硫鸟嘌呤(片剂)', genericName: '硫鸟嘌呤', icon: 'rx', brief: '1.急性淋巴细胞白血病及急性非淋巴白血病的诱导缓解期及继续治疗期。2.慢性粒细胞白血病的慢性期及急变期。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '氟达拉滨(片剂，注射剂)', genericName: '氟达拉滨', icon: 'rx', brief: '用于β细胞性慢性淋巴细胞白血病(CLL)患者的治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-6`, name: '异环磷酰胺(注射剂)', genericName: '异环磷酰胺', icon: 'rx', brief: '用于睾丸肿瘤、宫颈癌、乳腺癌、非小细胞肺癌、小细胞肺癌、软组织肉瘤尤文肉瘤、非霍奇金淋巴瘤、霍奇金淋巴瘤。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-7`, name: '阿糖胞苷(注射剂)', genericName: '阿糖胞苷', icon: 'rx', brief: '用于成人和儿童急性非淋巴细胞性白血病的诱导缓解和维持治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-8`, name: '氟尿嘧啶(片剂,注射剂,氯化钠注射液,葡萄糖注射液)', genericName: '氟尿嘧啶', icon: 'rx', brief: '1.恶性葡萄胎，绒毛膜上皮癌的主要化疗药物。2.乳腺癌、消化道肿瘤、卵巢癌和原发性支气管肺癌的辅助化疗和姑息治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-9`, name: '替加氟(片剂,胶囊,注射剂,氯化钠注射液,栓剂)', genericName: '替加氟', icon: 'rx', brief: '1.治疗消化道肿瘤，对胃癌、结肠癌、直肠癌有一定疗效。2.治疗乳腺癌、支气管肺癌和肝癌等。还可用于膀胱癌、前列腺癌、肾癌等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-10`, name: '卡莫氟(片剂)', genericName: '卡莫氟', icon: 'rx', brief: '用于消化道癌(食管癌、胃癌、结肠癌、直肠癌)，乳腺癌亦有效。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-11`, name: '地西他滨', genericName: '地西他滨', icon: 'rx', brief: '用于骨髓增生异常综合征(MDS)。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-12`, name: '吉西他滨(注射剂)', genericName: '吉西他滨', icon: 'rx', brief: '1.用于局部晚期或已转移的非小细胞肺癌。2.局部晚期或已转移的胰腺癌，主紫杉醇联合用于治疗经辅助/新辅助化疗后复发，不能切除的、局部复发或转移性乳腺癌。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-13`, name: '卡培他滨(片剂)', genericName: '卡培他滨', icon: 'rx', brief: '用于结肠癌辅助化疗、结肠直肠癌、乳腺癌联合化疗或单药化疗、胃癌。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-14`, name: '去氧氟尿苷(片剂，胶囊)', genericName: '去氧氟尿苷', icon: 'rx', brief: '用于胃癌、结肠癌、直肠癌、乳腺癌、宫颈癌、膀胱癌。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-15`, name: '替吉奥(片剂，胶囊)', genericName: '替吉奥', icon: 'rx', brief: '用于不能切除的局部晚期或转移性胃癌。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'plant-alkaloids') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '长春新碱(注射剂)', genericName: '长春新碱', icon: 'rx', brief: '用于急性白血病，霍奇金病、恶性淋巴瘤，也用于乳腺癌、支气管肺癌、软组织肉瘤、神经母细胞瘤等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '长春地辛(注射剂)', genericName: '长春地辛', icon: 'rx', brief: '对非小细胞肺癌、小细胞肺癌、恶性淋巴瘤、乳腺癌、食管癌及恶性黑色素瘤等恶性肿瘤有效。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '长春瑞滨(软胶囊，注射剂)', genericName: '长春瑞滨', icon: 'rx', brief: '用于IIB~IV期非小细胞肺癌，伴肺外转移，且不能耐受静脉给药的患者。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '依托泊苷(软胶囊,注射剂)', genericName: '依托泊苷', icon: 'rx', brief: '治疗小细胞肺癌，恶性淋巴瘤，恶性生殖细胞瘤，白血病，对神经母细胞瘤， 横纹肌肉瘤，卵巢癌，非小细胞肺癌，胃癌和食管癌等有一定疗效。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '替尼泊苷(注射剂)', genericName: '替尼泊苷', icon: 'rx', brief: '用于治疗恶性淋巴瘤、中枢神经系统肿瘤和膀胱癌。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-6`, name: '托泊替康', genericName: '托泊替康', icon: 'rx', brief: '用于小细胞肺癌和卵巢癌的治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-7`, name: '伊立替康(注射剂)', genericName: '伊立替康', icon: 'rx', brief: '用于成人转移性大肠癌的治疗，对于经含氟尿嘧啶化疗失败的患者，本品可作为二线治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-8`, name: '紫杉醇(注射剂)', genericName: '紫杉醇', icon: 'rx', brief: '1.与铂制剂联合应用治疗卵巢癌。2.常规治疗失败后的转移性乳腺癌的治疗。 3.非小细胞肺癌。4.与多柔比星、环磷酰胺联合治疗结节阳性乳腺癌。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-9`, name: '多西他赛(注射剂)', genericName: '多西他赛', icon: 'rx', brief: '用于局部晚期或转移性乳腺癌的治疗，局部晚期或转移性非小细胞肺癌的治疗包括以顺铂为主的化疗失败后。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-10`, name: '高三尖杉酯碱(注射剂,氯化钠注射液)', genericName: '高三尖杉酯碱', icon: 'rx', brief: '用于各型急性非淋巴细胞白血病的诱导缓解期及继续治疗阶段。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-11`, name: '羟喜树碱(注射剂,氯化钠注射液)', genericName: '羟喜树碱', icon: 'rx', brief: '用于原发性肝癌、胃癌、头颈部癌、膀胱癌及直肠癌。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-12`, name: '斑蝥酸钠+维生素B(注射剂)', genericName: '斑蝥酸钠+维生素B', icon: 'rx', brief: '用于原发性肝癌、肺癌及白细胞低下症，亦可用于肝炎、肝硬化及乙型肝炎携带者。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-13`, name: '榄香烯(口服乳剂，注射剂)', genericName: '榄香烯', icon: 'rx', brief: '合并放、化疗常规方案用于肺癌、肝癌、食管癌、鼻咽癌、脑瘤、骨转移癌等恶性肿瘤。并可用于介人、腔内化疗及癌性胸腹水的治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-14`, name: '三尖杉酯碱(注射剂)', genericName: '三尖杉酯碱', icon: 'rx', brief: '用于急性髓细胞性白血病，对骨髓增生异常综合征、真性红细胞增多症，慢性髓细胞白血病亦有一定的疗效。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'cytotoxic-antibiotics') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '放线菌素D(注射剂)', genericName: '放线菌素D', icon: 'rx', brief: '1.对霍奇金病及神经母细胞瘤疗效突出。2.无转移的绒癌初治。3.对睾丸癌有效，一般均与其他药物联合应用。4.与放疗联合治疗儿童肾母细胞瘤，对尤文肉瘤和横纹肌肉瘤亦有效。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '多柔比星(注射剂)', genericName: '多柔比星', icon: 'rx', brief: '用于急性白血病、淋巴瘤、软组织和骨肉瘤、儿童恶性肿瘤及成人实体瘤，尤其用于乳腺癌和肺癌。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '柔红霉素(注射剂)', genericName: '柔红霉素', icon: 'rx', brief: '1.急性粒细胞白血病，亦用于治疗早幼粒性白血病。2.急性淋巴细胞性白血病。3.其他肿瘤:对神经母细胞瘤及横纹肌肉瘤有良好的疗效。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '阿柔比星(注射剂)', genericName: '阿柔比星', icon: 'rx', brief: '治疗小细胞肺癌，恶性淋巴瘤，恶性生殖细胞瘤，白血病，对神经母细胞瘤， 横纹肌肉瘤，卵巢癌，非小细胞肺癌，胃癌和食管癌等有一定疗效。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '吡柔比星(注射剂)', genericName: '吡柔比星', icon: 'rx', brief: '用于乳腺癌、恶性淋巴瘤、急性白血病、头颈部恶性肿瘤、胃癌、泌尿生殖系统肿瘤等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-6`, name: '表柔比星(注射剂)', genericName: '表柔比星', icon: 'rx', brief: '1.治疗恶性淋巴瘤、乳腺癌、肺癌、软组织肉瘤、食管癌、胃癌、肝癌、胰腺癌、黑色素瘤、结肠直肠癌、卵巢癌、多发性骨髓瘤、白血病。2.膀胱内给药有助于浅表性膀胱癌、原位癌的治疗和预防经尿道切除术后的复发。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-7`, name: '米托蒽醌(注射剂，葡萄糖注射液)', genericName: '米托蒽醌', icon: 'rx', brief: '用于恶性淋巴瘤、乳腺癌、急性白血病、肺癌、前列腺癌等，需遵医嘱使用。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-8`, name: '盐酸米托蒽醌氯化钠注射液', genericName: '米托蒽醌', icon: 'rx', brief: '用于恶性淋巴瘤、乳腺癌和急性白血病。对肺癌、黑色素瘤、软组织肉瘤、多发性骨髓瘤、肝癌、大肠癌、肾癌、前列腺癌、子宫内膜癌、睾丸肿瘤、卵巢癌和头颈部癌也有一定疗效。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-9`, name: '伊达比星(注射剂)', genericName: '伊达比星', icon: 'rx', brief: '用于成人急性非淋巴细胞性白血病的一线治疗，以及复发和难治患者的诱导缓解治疗。作为二线治疗药物用于成人和儿童急性淋巴细胞性白血病。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-10`, name: '平阳霉素(注射剂)', genericName: '平阳霉素', icon: 'rx', brief: '用于唇癌、舌癌、齿龈癌、鼻咽癌等头颈部鳞癌。亦可用于治疗皮肤癌、乳服癌、宫颈癌、食管癌、阴茎癌、外阴癌、恶性淋巴癌和坏死性肉芽肿等。对肝癌也有一定疗效。对翼状胬肉有显著疗效。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-11`, name: '丝裂霉素(注射剂)', genericName: '丝裂霉素', icon: 'rx', brief: '用于胃癌、肺癌、乳腺癌，也用于肝癌、胰腺癌、结直肠癌、食管癌、卵巢癌及癌性腔内积液。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-12`, name: '博来霉素(注射剂)', genericName: '博来霉素', icon: 'rx', brief: '用于皮肤癌，头颈部癌，食管癌，肺癌，恶性淋巴瘤，网状细胞肉瘤，霍奇金病，子宫颈癌。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'other-antineoplastic') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '顺铂(注射剂,氯化钠注射液)', genericName: '顺铂', icon: 'rx', brief: '用于非精原细胞性生殖细胞癌、晚期顽固性卵巢癌、晚期顽固性膀胱癌、顽固性头颈鳞状细胞癌的姑息治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '卡铂(注射剂)', genericName: '卡铂', icon: 'rx', brief: '用于治疗晚期上皮来源的卵巢癌。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '奥沙利铂(注射剂)', genericName: '奥沙利铂', icon: 'rx', brief: '一线应用治疗转移性结直肠癌；辅助治疗原发肿瘤完全切除后的期结肠癌', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '洛铂(注射剂)', genericName: '洛铂', icon: 'rx', brief: '用于治疗乳腺癌、小细胞肺癌及慢性粒细胞白血病。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '奈达铂(注射剂)', genericName: '奈达铂', icon: 'rx', brief: '用于乳腺癌、恶性淋巴瘤、急性白血病、头颈部恶性肿瘤、胃癌、泌尿生殖系统肿瘤等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-6`, name: '吉非替尼(片剂)', genericName: '吉非替尼', icon: 'rx', brief: '用于治疗既往接受过化学治疗的局部晚期或转移性非小细胞肺癌。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-7`, name: '伊马替尼(片剂，胶囊)', genericName: '伊马替尼', icon: 'rx', brief: '1.费城染色体阳性的慢性髓性白血病的慢性期、加速期或急变期。2.不能切除和(或)发生转移的恶性胃肠道间质瘤的成人患者。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-8`, name: '埃克替尼(片剂)', genericName: '埃克替尼', icon: 'rx', brief: '用于局部晚期或转移性非小细胞肺癌(NSCLC)。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-9`, name: '达沙替尼(片剂)', genericName: '达沙替尼', icon: 'rx', brief: '用于对伊马替尼耐药或不耐受的费城染色体阳性(Ph+)慢性髓细胞白血病慢性期、加速期和急变期成年患者。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-10`, name: '门冬酰胺酶(注射剂)', genericName: '门冬酰胺酶', icon: 'rx', brief: '用于治疗急性淋巴细胞性白血病、急性粒细胞性白血病、急性单核细胞性白病、慢性淋巴细胞性白血病、霍奇金病及非霍奇金病淋巴瘤、黑色素瘤等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-11`, name: '羟基脲(片剂，胶囊)', genericName: '羟基脲', icon: 'rx', brief: '用于慢性粒细胞白血病；对黑色素瘤、肾癌、头颈部癌有一定疗效，与放疗联合对头颈部及宫颈鳞癌有效。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-12`, name: '维A酸(片剂，胶囊)', genericName: '维A酸', icon: 'rx', brief: '1.急性早幼粒细胞白血病，并可作为维持治疗药物。2.痤疮、扁平苔藓、白斑、 毛发红糠疹和面部糠疹等。3.可作为银屑病、鱼鳞病的辅助治疗，也可用于治疗多发性寻常疣以及角化异常类的各种皮肤病。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-13`, name: '安吖啶(注射剂)', genericName: '安吖啶', icon: 'rx', brief: '用于急性白血病和恶性淋巴瘤。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-14`, name: '雌莫司汀(胶囊)', genericName: '雌莫司汀', icon: 'rx', brief: '用于晚期前列腺癌，尤其是激素难治性前列腺癌。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-15`, name: '甘氨双唑钠(注射剂)', genericName: '甘氨双唑钠', icon: 'rx', brief: '用于头颈部肿瘤、食管癌、肺癌等实体肿瘤进行放射治疗的病人。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-16`, name: '甲异靛(片剂)', genericName: '甲异靛', icon: 'rx', brief: '用于慢性粒细胞白血病。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-17`, name: '六甲蜜胺(片剂，胶囊)', genericName: '六甲蜜胺', icon: 'rx', brief: '用于卵巢癌、小细胞肺癌、恶性淋巴瘤、子宫内膜癌的联合化疗，对卵巢癌及SCLC疗效尤佳。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-18`, name: '三氧化二砷(注射剂，氯化钠注射液)', genericName: '三氧化二砷', icon: 'rx', brief: '用于急性早幼粒细胞白血病、原发性肝癌晚期。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'hormones-antagonists') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '戈那瑞林(注射剂)', genericName: '戈那瑞林', icon: 'rx', brief: '鉴别诊断男性或女性由于下丘脑或垂体功能低下所引起的生育障碍，性腺萎缩性的性腺功能不足、乳溢性闭经、原发和继发性闭经、绝经和早熟绝经、垂体肿瘤、垂体的器官损伤和事实上的下丘脑功能障碍等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '戈舍瑞林(缓释植入剂)', genericName: '戈舍瑞林', icon: 'rx', brief: '用于前列腺癌、乳腺癌、子官内膜异位症。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '亮丙瑞林(微球注射剂)', genericName: '亮丙瑞林', icon: 'rx', brief: '用于子宫内膜异位症、子宫肌瘤、雌激素受体阳性的绝经前乳腺癌、前列腺癌、 中枢性性早熟。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '曲普瑞林(注射剂)', genericName: '曲普瑞林', icon: 'rx', brief: '前列腺癌、性早熟、生殖器内外的子官内膜异位症、女性不孕症、手术前子宫肌瘤', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '他莫昔芬(片剂)', genericName: '他莫昔芬', icon: 'rx', brief: '用于治疗女性复发转移性乳腺癌及乳腺癌手术后转移的辅助治疗，预防复发。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-6`, name: '阿那曲唑(片剂)', genericName: '阿那曲唑', icon: 'rx', brief: '1.绝经后妇女的晚期乳腺癌。雌激素受体阴性病人，若对他莫音芬呈现阳性的临床反应，可考虑使用本品。2.绝经后妇女雌激素阳性的早期乳腺癌的辅助治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-7`, name: '比卡鲁胺(片剂，胶囊)', genericName: '比卡鲁胺', icon: 'rx', brief: '与LHRH类似物或外科睾丸切除术联合应用于晚期前列腺癌的治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-8`, name: '氟他胺(片剂，胶囊)', genericName: '氟他胺', icon: 'rx', brief: '用于以前未经治疗，或对激素控制疗法无效或失效的晚期前列腺癌症病人， 可被单独使用或与LHRH激动剂合用。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-9`, name: '来曲唑(片剂)', genericName: '来曲唑', icon: 'rx', brief: '用于绝经后激素受体阳性乳腺癌（晚期/辅助治疗）及促排卵，需遵医嘱使用。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-10`, name: '托瑞米芬(片剂)', genericName: '托瑞米芬', icon: 'rx', brief: '用于绝经后妇女雌激素受体阳性，或不详的转移性乳腺癌。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-11`, name: '依西美坦(片剂，胶囊)', genericName: '依西美坦', icon: 'rx', brief: '用于他莫昔芬治疗后病情进展的绝经后晚期乳腺癌患者。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'immunostimulants') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '重组人粒细胞刺激因子(注射剂)', genericName: '重组人粒细胞刺激因子', icon: 'rx', brief: '1.促进骨髓移植后中性粒细胞计数增加。2.癌症化疗引起的中性粒细胞减少症。 3.骨髓增生异常综合征伴发的中性粒细胞减少症。4.再生障碍性贫血伴发的中性粒细胞减少症。5.先天性、特发性中性粒细胞减少症。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '聚乙二醇化重组人粒细胞刺激因子(注射剂)', genericName: '聚乙二醇化重组人粒细胞刺激因子', icon: 'rx', brief: '非骨髓性恶性肿瘤患者在接受会发生有临床意义发热性中性粒细胞减少的抑制骨髓的抗肿瘤药治疗时，使用本品可降低发热性中性粒细胞减少引起的感染发生率。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '重组人粒细胞巨噬细胞刺激因子(注射剂)', genericName: '重组人粒细胞巨噬细胞刺激因子', icon: 'rx', brief: '用于肿瘤放化疗后白细胞减少、骨髓造血障碍、骨髓增生异常综合征及感染预防', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '重组人干扰素a1b(注射剂)', genericName: '重组人干扰素a1b', icon: 'rx', brief: '用于病毒性疾病和某些恶性肿瘤。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '重组人干扰素a2a(注射剂)', genericName: '重组人干扰素a2a', icon: 'rx', brief: '用于慢性乙型/丙型肝炎、尖锐湿疣等病毒性疾病及白血病、淋巴瘤等肿瘤。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-6`, name: '聚乙二醇干扰素a2a(注射剂)', genericName: '聚乙二醇干扰素a2a', icon: 'rx', brief: '1.成人慢性乙型肝炎。2.之前未接受过治疗的慢性丙型肝炎成年患者。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-7`, name: '重组人干扰素a2b(注射剂)', genericName: '重组人干扰素a2b', icon: 'rx', brief: '1.病毒性疾病，如急慢性病毒性肝炎、带状疱疹、尖锐湿疣。2.肿瘤。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-8`, name: '聚乙二醇干扰素c2b(注射剂)', genericName: '聚乙二醇干扰素c2b', icon: 'rx', brief: '用于成人的慢性丙型肝炎，也可用于治疗HBeAg阳性的慢性乙型肝炎。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-9`, name: '重组人白介素-11(注射剂)', genericName: '重组人白介素-11', icon: 'rx', brief: '1.肿瘤，尤其肾癌、恶性黑色素瘤及癌性胸、腹腔积液。2.其他恶性肿瘤和免疫功能低下病人的综合治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-10`, name: '肌苷(注射剂)', genericName: '肌苷', icon: 'rx', brief: '1.各种原因所致的白细胞减少和血小板减少、心力衰竭、心绞痛、肝炎等辅助治疗。2.视神经萎缩、中心性浆液性脉络膜视网膜病变的辅助治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-11`, name: '氨肽素(片剂)', genericName: '氨肽素', icon: 'rx', brief: '用于原发性血小板减少性紫癜、再生障碍性贫血、白细胞减少症。亦可用于银屑病。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-12`, name: '鲨肝醇(片剂)', genericName: '鲨肝醇', icon: 'rx', brief: '各种原因引起的白细胞减少症，如放射性、抗肿瘤药物等所致的白细胞减少症。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-13`, name: '维生素B(片剂)', genericName: '维生素B', icon: 'rx', brief: '各种原因引起的白细胞减少症，急性粒细胞减少症，尤其是对肿瘤化学和放射治疗以及苯中毒等引起的白细胞减少症。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-14`, name: '乌苯美司(片剂，胶囊)', genericName: '乌苯美司', icon: 'rx', brief: '用于晚期前列腺癌，尤其是激素难治性前列腺癌。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-15`, name: '胸腺法新(注射剂)', genericName: '胸腺法新', icon: 'rx', brief: '用于慢性乙型肝炎及作为免疫损害病者的疫苗免疫应答增强剂。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'immunosuppressants') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '来氟米特(片剂，胶囊)', genericName: '来氟米特', icon: 'rx', brief: '用于成人类风湿关节炎及狼疮性肾炎。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '吗替麦考酚酯(片剂，胶囊，干混悬剂)', genericName: '吗替麦考酚酯', icon: 'rx', brief: '主要用于器官移植抗排异及自身免疫病（如狼疮肾炎、类风湿关节炎）', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '麦考酚钠(肠溶片)', genericName: '麦考酚钠', icon: 'rx', brief: '用于接受同种异体肾移植成年患者急性排斥反应的预防。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '西罗莫司(片剂，胶囊，口服溶液)', genericName: '西罗莫司', icon: 'rx', brief: '用于13岁或以上的接受肾移植的患者，预防器官排斥。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '抗人T细胞兔免疫球蛋白(注射剂)', genericName: '抗人T细胞兔免疫球蛋白', icon: 'rx', brief: '器官移植后免疫排斥反应及自身免疫性疾病（如类风湿关节炎、红斑狼疮）治疗', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-6`, name: '兔抗人胸腺细胞免疫球蛋白(注射剂)', genericName: '兔抗人胸腺细胞免疫球蛋白', icon: 'rx', brief: '1.预防和治疗器官排斥反应。2.预防造血干细胞移植术后的急性和慢性移植物抗宿主病。3.治疗激素耐受的移植物抗宿主病、再生障碍性贫血。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-7`, name: '巴利昔单抗(注射剂)', genericName: '巴利昔单抗', icon: 'rx', brief: '用于预防肾移植术后的早期急性器官排斥。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-8`, name: '环孢素(胶囊，软胶囊，口服溶液，注射剂)', genericName: '环孢素', icon: 'rx', brief: '1.器官移植:预防肾、肝、心脏、心肺联合、肺和胰腺移植的排斥反应；治疗既往接受其他免疫抑制剂治疗但出现排斥反应的患者。2.骨髓移植:预防移植物排斥反应及移植物抗宿主病的初期预防和治疗。3.经其他免疫抑制剂治疗无效的狼疮肾炎、难治性肾病综合征等自身免疫性疾病。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-9`, name: '硫唑嘌呤(片剂)', genericName: '硫唑嘌呤', icon: 'rx', brief: '1.防止器官移植病人发生的排斥反应。2.严重的类风湿性关节炎、系统性红狼疮、皮肌炎、自身免疫性慢性活动性肝炎、自发性血小板减少性紫癜。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-10`, name: '吡非尼酮(胶囊)', genericName: '吡非尼酮', icon: 'rx', brief: '用于确诊或疑似特发性肺纤维化的治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-11`, name: '咪唑立宾(片剂)', genericName: '咪唑立宾', icon: 'rx', brief: '用于抑制肾移植时的排斥反应。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-12`, name: '沙利度胺(片剂，胶囊)', genericName: '沙利度胺', icon: 'rx', brief: '用于控制瘤型麻风反应症。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'antiinflammatory-antirheumatic') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '双氯芬酸(片剂，胶囊，缓释片，缓释胶囊)', genericName: '双氯芬酸', icon: 'rx', brief: '用于炎性和退行性风湿病、非关节性风湿性病、痛风急性发作、创伤后及术后炎症性疼痛、妇科中出现的疼痛或炎症，对耳、鼻、喉的严重痛性感染可作为辅助治疗药，对成年和儿童的发热有解热作用。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '吲哚美辛(片剂，胶囊，缓释片，栓剂)', genericName: '吲哚美辛', icon: 'rx', brief: '关节炎，可缓解疼痛和肿胀；软组织损伤和炎症；解热；治疗偏头痛、痛经、手术后痛、创伤后痛等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '氨糖美辛(肠溶片，肠溶胶囊)', genericName: '氨糖美辛', icon: 'rx', brief: '强直性脊椎炎、颈椎病，亦可用于肩周炎、风湿性或类风湿性关节炎等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '醋氯芬酸（片剂，胶囊）', genericName: '醋氯芬酸', icon: 'rx', brief: '骨关节炎、类风湿性关节炎和强直性脊椎炎等引起的疼痛和炎症的症状治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '舒林酸（片剂，胶囊）', genericName: '舒林酸', icon: 'rx', brief: '类风湿关节炎，退行性关节病。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-6`, name: '酮咯酸+氨丁三醇', genericName: '酮咯酸+氨丁三醇', icon: 'rx', brief: '用于需要阿片水平镇痛药的急性较严重疼痛的短期治疗，通常用于手术后镇痛。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-7`, name: '吡罗昔康（片剂，胶囊）', genericName: '吡罗昔康', icon: 'rx', brief: '缓解各种关节炎及关节周围炎性软组织病变的疼痛和肿胀的症状。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-8`, name: '氯诺昔康(注射剂)', genericName: '氯诺昔康', icon: 'rx', brief: '手术后急性中度疼痛的短期治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-9`, name: '美洛昔康（片剂，胶囊）', genericName: '美洛昔康', icon: 'rx', brief: '骨关节炎症状加重时的短期症状治疗，类风湿性关节炎和强直性脊柱炎的长期症状治疗', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-10`, name: '吡非尼酮(胶囊)', genericName: '布洛芬', icon: 'otc', brief: '1.缓解轻至中度疼痛，如头痛、关节痛、偏头痛、牙痛、肌肉痛、神经痛、痛经。2.普通感冒或流行性感冒引起的发热。3.外用缓解局部软组织疼痛。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-11`, name: '小儿布洛芬', genericName: '小儿布洛芬', icon: 'otc', brief: '1.儿童普通感冒或流行性感冒引起的发热。2.缓解儿童轻至中度疼痛。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-12`, name: '右旋布洛芬', genericName: '右旋布洛芬', icon: 'rx', brief: '1.感冒等疾病引起的发热、头痛。2.减轻或消除轻、中度疼痛或炎症。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-13`, name: '精氨酸+布洛芬（片剂，颗粒剂，散剂)', genericName: '精氨酸+布洛芬', icon: 'otc', brief: '牙痛、痛经、因创伤引起的疼痛、关节和韧带痛、背痛、头痛，以及流感引起的发热。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-14`, name: '氟比洛芬（注射剂，凝胶贴膏）', genericName: '氟比洛芬', icon: 'otc', brief: '用于下列疾病及症状的镇痛、消炎：骨关节炎、肩周炎、肌腱及腱鞘炎、腱鞘周围炎、肱骨外上髁炎、肌肉痛、外伤所致肿胀、疼痛。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-15`, name: '索洛芬钠凝胶膏', genericName: '右旋布洛芬', icon: 'rx', brief: '类风湿性关节炎、骨性关节炎、腰痛、肩周炎、颈肩腕综合征，以及手术后外伤后及拔牙后的镇痛消炎，急性上呼吸道炎症的解热镇痛。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-16`, name: '萘普生（片剂，胶囊，缓释片，缓释胶囊）', genericName: '萘普生', icon: 'otc', brief: '缓解轻至中度疼痛，如关节痛、神经痛、肌肉痛、偏头痛、头痛、痛经、牙痛。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-17`, name: '氯芬那酸', genericName: '氯芬那酸', icon: 'rx', brief: '类风湿性关节炎、风湿性关节炎等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-18`, name: '艾瑞昔布', genericName: '艾瑞昔布', icon: 'otc', brief: '缓解骨关节炎的疼痛症状。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-19`, name: '帕瑞昔布', genericName: '帕瑞昔布', icon: 'otc', brief: '手术后疼痛的短期治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-20`, name: '塞来昔布', genericName: '塞来昔布', icon: 'rx', brief: '1.缓解骨关节炎的症状和体征。2.缓解成人类风湿关节炎的症状和体征。3.治疗成人急性疼痛。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-21`, name: '依托考昔', genericName: '依托考昔', icon: 'rx', brief: '1.治疗骨关节炎急性期和慢性期的症状和体征。2.治疗急性痛风性关节炎。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-22`, name: '萘丁美酮', genericName: '萘丁美酮', icon: 'otc', brief: '1.骨关节炎和类风湿性关节炎。2.软组织风湿病。3.运动性软组织损伤、扭伤和挫伤等。4.其他如手术后疼痛、外伤后疼痛、牙痛、拔牙后痛、痛经等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-23`, name: '尼美舒利', genericName: '尼美舒利', icon: 'rx', brief: '主要用于骨关节炎、类风湿关节炎、术后疼痛、痛经及发热等轻至中度疼痛和炎症性疾病。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-24`, name: '利凝胶', genericName: '利凝胶', icon: 'otc', brief: '1.慢性关节炎症。2.手术和急性创伤后的疼痛。3.耳鼻咽部炎症引起的疼痛。4.痛经。5.上呼吸道感染引起的发热症状等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-25`, name: '艾拉莫德', genericName: '艾拉莫德', icon: 'otc', brief: '活动性类风湿性关节炎。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-26`, name: '氨基葡萄糖', genericName: '氨基葡萄糖', icon: 'rx', brief: '治疗和预防全身各部位的骨关节炎，包括膝关节、肩关节、髋关节、手腕关节。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-27`, name: '白芍总苷', genericName: '白芍总苷', icon: 'rx', brief: '类风湿性关节炎。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-28`, name: '草乌甲素', genericName: '草乌甲素', icon: 'otc', brief: '风湿性及类风湿性关节炎、腰肌劳损、肩周炎、四肢扭伤、挫伤等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-29`, name: '青霉胺', genericName: '青霉胺', icon: 'otc', brief: '1.重金属中毒、肝豆状核变性、胱氨酸尿及其结石。2.其他药物无效的严重活动性类风湿性关节炎。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-30`, name: '羟氯喹', genericName: '羟氯喹', icon: 'rx', brief: '类风湿性关节炎，青少年慢性关节炎，盘状和系统性红斑狼疮，以及由阳光引发或加剧的皮肤病变。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'joint-muscle-topical') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '汉防己甲素', genericName: '汉防己甲素', icon: 'rx', brief: '1.风湿痛、关节痛、神经痛。2.与小剂量放射合并用于肺癌。3.单纯硅肺I、Ⅱ、Ⅲ期及各期煤硅肺病。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '双氯芬酸二乙胺', genericName: '双氯芬酸二乙胺', icon: 'rx', brief: '1.缓解肌肉、软组织和关节的轻至中度疼痛等。2.用于骨关节炎的对症治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '樟脑（软膏剂，搽剂，醑剂)', genericName: '樟脑', icon: 'rx', brief: '肌肉痛、关节痛及神经痛及皮肤瘙痒。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'antigout') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '别嘌醇', genericName: '别嘌醇', icon: 'rx', brief: '1.原发性和继发性高尿酸血症，尤其是尿酸生成过多而引起的高尿酸血症。2.反复发作或慢性痛风者。3.痛风石。4.尿酸性肾结石、尿酸性肾病。5.有肾功能不全的高尿血症。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '秋水仙碱', genericName: '秋水仙碱', icon: 'rx', brief: '痛风急性发作，通过抑制白细胞趋化、减少炎症反应，快速缓解关节红肿热痛。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '苯溴马隆', genericName: '苯溴马隆', icon: 'rx', brief: '原发性高尿酸血症、痛风性关节炎间歇期及痛风结节肿，通过抑制肾小管尿酸重吸收，促进尿酸排泄，降低血尿酸水平。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '非布司他', genericName: '非布司他', icon: 'rx', brief: '痛风患者长期降尿酸治疗，通过抑制黄嘌呤氧化酶减少尿酸生成，降低血尿酸水平，预防痛风发作。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'bone-therapy') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '阿仑膦酸钠', genericName: '阿仑膦酸钠', icon: 'rx', brief: '1.绝经后妇女的骨质疏松症，以预防髋部和脊柱骨折。2.男性骨质疏松以增加骨量。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '利塞膦酸钠（片剂，胶囊)', genericName: '利塞膦酸钠', icon: 'rx', brief: '治疗和预防绝经后妇女的骨质疏松症。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '氯膦酸二钠', genericName: '氯膦酸二钠', icon: 'rx', brief: '治疗恶性肿瘤引起的高钙血症及骨质溶解。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '帕米膦酸二钠（注射剂，葡萄糖注射液）', genericName: '帕米膦酸二钠', icon: 'rx', brief: '1.肿瘤引起的高钙血症。2.乳腺癌溶骨性骨转移和多发性骨髓瘤骨质溶解。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'other-musculoskeletal') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '骨肽', genericName: '骨肽', icon: 'rx', brief: '促进骨折愈合，也可用于增生性骨关节疾病及类风湿和风湿性关节炎等症状改善。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '玻璃酸钠', genericName: '玻璃酸钠', icon: 'rx', brief: '', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'antiparasitic') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '双碘喹啉(片剂)', genericName: '双碘喹啉', icon: 'rx', brief: '治疗轻型或无明显症状的阿米巴痢疾；与依米丁、甲硝唑合用，治疗急性阿米巴痢疾及较顽固病例。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '伯氨喹(片剂)', genericName: '伯氨喹', icon: 'rx', brief: '根治间日疟和控制疟疾传播。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '蒿甲醚(片剂，胶囊，胶丸，注射剂)', genericName: '蒿甲醚', icon: 'rx', brief: '各类疟疾的治疗，包括抗氯喹恶性疟的治疗，如恶性疟和间日疟。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '奎宁(片剂,注射液)', genericName: '奎宁', icon: 'rx', brief: '治疗耐氯喹和耐多种药物虫株所致的恶性疟。也可用于治疗间日疟。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '氯喹(片剂，注射剂)', genericName: '氯喹', icon: 'rx', brief: '1.治疗对氯喹敏感的恶性疟、间日疟及三日疟。2.疟疾症状的抑制性预防。3.治疗肠外阿米巴病、结缔组织病、光敏感性疾病等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-6`, name: '双氢青蒿素(片剂)', genericName: '双氢青蒿素', icon: 'rx', brief: '用于治疗疟疾，尤其是恶性疟、间日疟，对氯喹耐药或凶险型疟疾有较好疗效。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-7`, name: '双氢青蒿素哌喹(片剂)', genericName: '双氢青蒿素哌喹', icon: 'rx', brief: '治疗恶性疟和间日疟。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-8`, name: '乙胺嘧啶(片剂)', genericName: '乙胺嘧啶', icon: 'rx', brief: 'HIV感染的成人及12岁以上儿童。疟疾的预防，也可用于治疗弓形虫病。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-9`, name: '咯萘啶(肠溶片，注射剂)', genericName: '咯萘啶', icon: 'rx', brief: '治疗脑型、凶险型及耐氯喹虫株所致的恶性疟，也用于治疗间日疟。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-10`, name: '哌喹(片剂)', genericName: '哌喹', icon: 'otc', brief: '疟疾的治疗，也可作症状抑制性预防用。2.硅沉着病。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-11`, name: '吡喹酮(片剂)', genericName: '吡喹酮', icon: 'otc', brief: '治疗血吸虫病、肝吸虫病、肺吸虫病、绦虫病等寄生虫感染，通过杀灭寄生虫发挥治疗作用。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-12`, name: '阿苯达唑(片剂，胶囊)', genericName: '阿苯达唑', icon: 'rx', brief: '1.治疗钩虫、蛔虫、鞭虫、烧虫、旋毛虫等线虫。2治疗囊虫和位虫病。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-13`, name: '甲苯咪唑(片剂)', genericName: '甲苯咪唑', icon: 'otc', brief: '治疗蛲虫病、蛔虫病、钩虫病、鞭虫病、粪类圆线虫病、绦虫病。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-14`, name: '哌嗪(片剂，胶囊，锭剂)', genericName: '哌嗪', icon: 'otc', brief: '蛔虫和蛲虫感染。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-15`, name: '克罗米通(软膏剂)', genericName: '克罗米通', icon: 'rx', brief: '治疗疥疮及皮肤瘙痒。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-16`, name: '林旦(软膏剂)', genericName: '林旦', icon: 'otc', brief: '疥疮和阴虱病。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-17`, name: '升华硫(软膏剂)', genericName: '升华硫', icon: 'rx', brief: '疥疮、头癣、痤疮、脂溢性皮炎、酒渣鼻、单纯糠疹、慢性湿疹。 【用法用量】外用涂于洗净的患处，一日1~2次。用于疥疮，将药膏涂于颈部以下的全身皮肤，每晚1次，3天为一疗程，换洗衣服、洗澡。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'nasal-medication') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '麻黄碱(滴鼻剂)', genericName: '麻黄碱', icon: 'rx', brief: '缓解鼻黏膜充血肿胀引起的鼻塞。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '羟甲唑啉(吸入剂，滴鼻剂)', genericName: '羟甲唑啉', icon: 'rx', brief: '急慢性鼻炎、鼻窦炎、过敏性鼻炎、肥厚性鼻炎。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '赛洛唑啉(滴鼻剂)', genericName: '赛洛唑啉', icon: 'rx', brief: '减轻急、慢性鼻炎、鼻窦炎等所致的鼻塞症状。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '呋麻(滴鼻剂)', genericName: '呋麻', icon: 'rx', brief: '缓解急、慢性鼻炎的鼻塞症状。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '奥洛他定(片剂，胶囊)', genericName: '奥洛他定', icon: 'rx', brief: '用于过敏性鼻炎、荨麻疹、湿疹等过敏性疾病，通过抗组胺和稳定肥大细胞膜缓解症状。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-6`, name: '氮革斯汀(片剂，吸入剂)', genericName: '氮革斯汀', icon: 'rx', brief: '季节性过敏性鼻炎(花粉症)，常年性过敏性鼻炎。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-7`, name: '色甘酸钠(滴鼻剂)', genericName: '色甘酸钠', icon: 'rx', brief: '防治过敏性鼻炎。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-8`, name: '左卡巴斯汀(吸入剂)', genericName: '左卡巴斯汀', icon: 'rx', brief: '过敏性鼻炎的症状治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-9`, name: '倍氯米松(吸入剂，粉雾剂)', genericName: '倍氯米松', icon: 'rx', brief: '1.治疗和预防支气管哮喘。2.预防和治疗常年性及季节性过敏性鼻炎，也可用于血管舒缩性鼻炎。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-10`, name: '布地奈德(吸入剂，粉雾剂)', genericName: '布地奈德', icon: 'otc', brief: '需使用糖皮质激素维持治疗以控制基础炎症的支气管哮喘患者。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-11`, name: '氟替卡松(吸入剂，粉雾剂)', genericName: '氟替卡松', icon: 'otc', brief: '1.预防、治疗哮喘。2.预防和治疗季节性过敏性鼻炎和常年性过敏性鼻炎。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-12`, name: '糠酸莫米松(吸入剂)', genericName: '糠酸莫米松', icon: 'rx', brief: '治疗成人、青少年和3~11岁儿童季节性或常年性鼻炎。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-13`, name: '曲安奈德(吸人剂)', genericName: '曲安奈德', icon: 'otc', brief: '治疗蛲虫病、蛔虫病、钩虫病、鞭虫病、粪类圆线虫病、绦虫病。预防和治疗常年性过敏性鼻炎或季节性过敏性鼻炎。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'inhaled-adrenergics') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '沙丁胺醇(吸入剂,粉雾剂)', genericName: '沙丁胺醇', icon: 'rx', brief: '缓解哮喘或慢性阻塞性肺部疾病患者的支气管痉挛，急性预防运动诱发的哮喘其他过敏原诱发的支气管痉挛。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '特布他林(吸入剂，粉雾剂)', genericName: '特布他林', icon: 'rx', brief: '支气管哮喘、慢性喘息性支气管炎、阻塞性肺气肿和其他肺部疾病引起的支气管痉挛。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '福莫特罗(吸入剂)', genericName: '福莫特罗', icon: 'rx', brief: '治疗和预防可逆性气道阻塞。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '布地奈德福莫特罗(吸入剂)', genericName: '布地奈德福莫特罗', icon: 'rx', brief: '哮喘和慢性阻塞性肺病。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '沙美特罗替卡松(吸入剂)', genericName: '沙美特罗替卡松', icon: 'rx', brief: '对哮喘进行常规治疗患者的联合用药。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'other-inhaled-obstructive') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '异丙托溴铵(吸入剂)', genericName: '异丙托溴铵', icon: 'rx', brief: '慢性阻塞性肺部疾病引起的支气管痉挛的维持治疗，包括慢性支气管炎和肺气肺。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '羟甲唑啉(吸入剂，滴鼻剂)', genericName: '羟甲唑啉', icon: 'rx', brief: '急慢性鼻炎、鼻窦炎、过敏性鼻炎、肥厚性鼻炎。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '复方异丙托溴铵(吸入剂)', genericName: '复方异丙托溴铵', icon: 'rx', brief: '治疗气道阻塞性疾病有关的可逆性支气管痉挛。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '噻托溴铵(吸入剂，粉雾剂)', genericName: '噻托溴铵', icon: 'rx', brief: '慢性阻塞性肺疾病的维持治疗，包括慢性支气管炎和肺气肿，伴随性呼吸困难的维持治疗及急性发作的预防。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '色甘酸钠(吸入剂)', genericName: '色甘酸钠', icon: 'rx', brief: '预防支气管哮喘及过敏性鼻炎。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'systemic-adrenergics') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '班布特罗(片剂,胶囊,颗粒剂,口服液体剂)', genericName: '班布特罗', icon: 'rx', brief: '支气管哮喘、COPD等，通过松弛支气管平滑肌缓解喘息，改善肺功能，减少急性发作。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '沙丁胺醇(片剂,胶囊,缓释片,注射剂)', genericName: '沙丁胺醇', icon: 'rx', brief: '支气管哮喘、COPD等，通过激动β2受体松弛支气管平滑肌，快速缓解喘息、气促，改善通气功能。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '特布他林(片剂,胶囊,注射剂)', genericName: '特布他林', icon: 'rx', brief: '支气管哮喘，慢性支气管炎，肺气肿和其他肺部疾病引起的支气管痉挛。 【用法用量】口服成人，开始1~2周，一次1.25mg,每日2~3次，以后可加至一次2.5mg, 每日3次；儿童，一日0.065mg/kg(一次总量不应超过1.25mg),分3次口服。静脉滴注成人每日0.5~0.75mg,分2~3次给药。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '丙卡特罗(片剂，胶囊，口服液体剂，颗粒剂)', genericName: '丙卡特罗', icon: 'rx', brief: '支气管哮喘、喘息性支气管炎、伴有支气管反应性增高的急性支气管炎、慢性阻塞性肺疾病。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '复方甲氧那明(胶囊)', genericName: '复方甲氧那明', icon: 'rx', brief: '支气管哮喘和喘息性支气管炎，以及其他呼吸系统疾病引起的咳嗽、咳痰、喘息等症状。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-6`, name: '氯丙那林(片剂)', genericName: '氯丙那林', icon: 'rx', brief: '氯丙那林为β2受体激动剂，主要用于支气管哮喘、喘息型支气管炎、慢性支气管炎伴肺气肿，通过扩张支气管缓解喘息，改善肺功能。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-7`, name: '茚达特罗(粉雾剂)', genericName: '茚达特罗', icon: 'rx', brief: '主要用于成人慢性阻塞性肺疾病（COPD）的维持治疗，通过扩张支气管改善肺功能。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'other-systemic-adrenergics') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '茶碱(缓释片，缓释胶囊)', genericName: '茶碱', icon: 'rx', brief: '1.支气管哮喘、喘息性支气管炎、阻塞性肺气肿等。2.心脏性哮喘。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '氨茶碱(片剂，缓释片，注射剂)', genericName: '氨茶碱', icon: 'rx', brief: '1.支气管哮喘、喘息型支气管炎、阻塞性肺气肿等缓解喘息症状。2.心源性肺水肿引起的哮喘。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '多索茶碱(片剂，胶囊，注射剂)', genericName: '多索茶碱', icon: 'rx', brief: '支气管哮喘、喘息性慢性支气管炎及其他支气管痉挛引起的呼吸困难。 【用法用量】口服成人每次0.2~0.4g,每日2次，饭前或饭后3小时服用。静脉注射成人每次0.2g,12小时给药1次，以25%葡萄糖注射液稀释至40ml缓慢静脉注射， 时间应在20分钟以上，5~10日为一疗程。静脉滴注成人0.3g,加入5%葡萄糖注射液或生理盐水注射液100ml中，缓慢静脉滴注，每日1次。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '二羟丙茶碱(片剂，注射剂)', genericName: '二羟丙茶碱', icon: 'rx', brief: '1.支气管哮喘、喘息型支气管炎、阻塞性肺气肿等缓解喘息症状。2.心源性肺水肿引起的哮喘。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '复方茶碱(片剂)', genericName: '复方茶碱', icon: 'rx', brief: '支气管哮喘。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-6`, name: '孟鲁司特(片剂，咀嚼片，颗粒剂)', genericName: '孟鲁司特', icon: 'rx', brief: '1.成人哮喘的预防和长期治疗。2.2~14岁儿童哮喘的预防和长期治疗。3.治疗对阿司匹林敏感的哮喘患者以及预防运动诱发的支气管收缩。4.减轻2~14岁儿童季节性过敏性鼻炎引起的症状。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-7`, name: '扎鲁司特(片剂)', genericName: '扎鲁司特', icon: 'rx', brief: '哮喘的预防和长期治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'cough-cold') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '氨溴索(片剂,胶囊,口服溶液、注射剂)', genericName: '氨溴索', icon: 'rx', brief: '1.伴有痰分泌不正常及排痰功能不良的急性、慢性肺部疾病。2.手术后肺部并发症的预防性治疗。3.早产儿及新生儿的婴儿呼吸窘迫综合征的治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '溴已新(片剂,注射剂)', genericName: '溴已新', icon: 'rx', brief: '慢性支气管炎、哮喘等引起的黏痰不易咳出的患者。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '桉柠蒎(肠溶软胶囊)', genericName: '桉柠蒎', icon: 'rx', brief: '1.急、慢性鼻窦炎。2.急慢性支气管炎、肺炎、支气管扩张、肺脓肿、慢性阻塞性肺部疾病、肺部真菌感染、肺结核和硅沉着病等呼吸道疾病。3.支气管造影术后，促进造影剂的排出。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '标准桃金娘油(肠溶软胶囊)', genericName: '桃金娘油', icon: 'rx', brief: '急、慢性鼻窦炎和支气管炎。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '福多司坦(片剂，胶囊)', genericName: '福多司坦', icon: 'rx', brief: '用于慢性支气管炎、支气管哮喘、肺气肿等，通过抑制痰液分泌、降低粘稠度，促进排痰，并具有抗炎作用。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-6`, name: '羧甲司坦(片剂，口服溶液)', genericName: '羧甲司坦', icon: 'rx', brief: '治疗慢性支气管炎、支气管哮喘等疾病引起的痰液黏稠、咳痰困难患者。 【用法用量】口服2~5岁儿童,一次100mg;6~12岁儿童,一次250mg;12岁以上) 童及成人,一次500mg,一日3次。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-7`, name: '乙酰半胱氨酸(片剂，胶囊，颗粒，吸入剂)', genericName: '乙酰半胱氨酸', icon: 'rx', brief: '1.浓稠痰黏液过多的呼吸系统疾病:急性支气管炎、慢性支气管炎急性发作、 支气管扩张症。2.肝衰竭早期治疗，以降低胆红素、提高凝血酶原活动度。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-8`, name: '喷托维林(片剂)', genericName: '喷托维林', icon: 'rx', brief: '各种原因引起的干咳。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-9`, name: '二氧丙嗪(片剂)', genericName: '二氧丙嗪', icon: 'rx', brief: '咳嗽，过敏性哮喘，荨麻疹及皮肤瘙痒症。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-10`, name: '右美沙芬(片剂，胶囊，颗粒剂，口服溶液)', genericName: '右美沙芬', icon: 'otc', brief: '干咳，包括上呼吸道感染、支气管炎等引起的咳嗽。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-11`, name: '复方甘草(片剂，口服溶液)', genericName: '甘草', icon: 'otc', brief: '镇咳祛痰。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-12`, name: '复方磷酸可待因(片剂，糖浆，口服溶液)', genericName: '复方磷酸可待因', icon: 'rx', brief: '1.伤风、流感、上呼吸道感染、咽喉及支气管刺激所引起的咳嗽、痰多咳嗽、 干咳、敏感性咳。2.因感冒、花粉症、过敏性鼻炎引起的流涕、流泪、打喷嚏、鼻塞和咽喉发痒。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-13`, name: '复方樟脑(酊剂)', genericName: '复方樟脑', icon: 'otc', brief: '干咳及腹泻。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-14`, name: '可愈(糖浆剂)', genericName: '可愈', icon: 'otc', brief: '感冒、流行性感冒及气管炎、支气管炎、咽炎、喉炎、肺炎、百日咳等引起的咳嗽。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'antihistamine-systemic') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '苯海拉明(片剂，胶囊，注射剂)', genericName: '苯海拉明', icon: 'rx', brief: '1.用于皮肤黏膜过敏。2.晕动病的防治。3.帕金森病和锥体外系症状。4.镇静， 催眠。5.治疗感冒或过敏所致咳嗽。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '茶苯海明(片剂)', genericName: '茶苯海明', icon: 'rx', brief: '防治晕动病，如晕车、晕船、晕机所致的恶心、呕吐。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '赛庚啶(片剂)', genericName: '赛庚啶', icon: 'rx', brief: '过敏性疾病，如荨麻疹、丘疹性荨麻疹、湿疹、皮肤瘙痒。 【用法用量】口服成人一次2~4mg,一日2~3次。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '异丙嗪(片剂，注射剂)', genericName: '异丙嗪', icon: 'rx', brief: '急、慢性鼻窦炎和支气管炎1.皮肤黏膜过敏。2.晕动症:晕车、晕船、晕飞机。3.恶心、呕吐。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '氯苯那敏(片剂,胶囊,注射剂)', genericName: '氯苯那敏', icon: 'rx', brief: '皮肤过敏症，也可用于过敏性鼻炎、血管舒缩性鼻炎、药物及食物过敏。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-6`, name: '氯雷他定(片剂,胶囊,糖浆)', genericName: '氯雷他定', icon: 'rx', brief: '1.缓解过敏性鼻炎有关的症状。2.减轻慢性荨麻疹、瘙痒性皮肤病及其他过敏性皮肤病的症状及体征。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-7`, name: '地氯雷他定(片剂，胶囊，糖浆，干混悬剂)', genericName: '地氯雷他定', icon: 'rx', brief: '1.浓稠痰黏液过多的呼吸系统疾病:急性支气管炎、慢性支气管炎急性发作、 支气管扩张症。2.肝衰竭早期治疗，以降低胆红素、提高凝血酶原活动度。快速缓解过敏性鼻炎的相关症状，还用于缓解慢性特发性荨麻疹的相关症状如瘙痒，并可减少荨麻疹的数量及大小。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-8`, name: '西替利嗪(片剂，胶囊，口服溶液)', genericName: '西替利嗪', icon: 'rx', brief: '季节性或常年性过敏性鼻炎及荨麻疹。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-9`, name: '左西替利嗪(片剂，胶囊，口服溶液)', genericName: '左西替利嗪', icon: 'rx', brief: '季节性或常年性过敏性鼻炎及荨麻疹。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-10`, name: '阿伐斯汀(胶囊)', genericName: '阿伐斯汀', icon: 'otc', brief: '过敏性鼻炎、过敏性皮肤疾病、慢性自发性荨麻疹、症状性皮肤划痕症、胆碱性荨麻疹、自发的后日性寒冷感冒荨麻疹、湿疹痕痒。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-11`, name: '咪唑斯汀(缓释片)', genericName: '咪唑斯汀', icon: 'otc', brief: '用于慢性荨麻疹、季节性/常年性过敏性鼻炎，通过抗H1受体缓解过敏症状。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-12`, name: '依巴斯汀(片剂)', genericName: '依巴斯汀', icon: 'rx', brief: '伴有或不伴有过敏性结膜炎的过敏性鼻炎。慢性特发性荨麻疹的对症治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-13`, name: '曲普利啶(片剂，胶囊)', genericName: '曲普利啶', icon: 'otc', brief: '治疗各种过敏性疾病，包括过敏性鼻炎、荨麻疹、过敏性结膜炎、皮肤瘙痒症等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-14`, name: '去氯羟嗪(片剂)', genericName: '去氯羟嗪', icon: 'otc', brief: '用于过敏性疾病，如急慢性荨麻疹。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'other-respiratory') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '贝美格(注射剂)', genericName: '贝美格', icon: 'rx', brief: '慢性荨麻疹、季节性/常年性过敏性鼻炎，通过抗H1受体缓解过敏症状。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '洛贝林(注射剂)', genericName: '洛贝林', icon: 'rx', brief: '各种原因引起的中枢性呼吸抑制，常用于新生儿窒息，一氧化碳、阿片中毒等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '尼可刹米(注射剂)', genericName: '尼可刹米', icon: 'rx', brief: '中枢性呼吸抑制及各种原因引起的呼吸抑制。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '多沙普仑(注射剂)', genericName: '多沙普仑', icon: 'rx', brief: '呼吸衰竭。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '二甲弗林(注射剂)', genericName: '二甲弗林', icon: 'rx', brief: '麻醉、催眠药物所引起的呼吸抑制及各种疾病引起的中枢性呼吸衰竭，以及手术、外伤等引起的虚脱和休克。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-6`, name: '牛肺表面活性剂(注射剂)', genericName: '牛肺表面活性剂', icon: 'rx', brief: '经临床和胸部放射线检查诊断明确的新生儿呼吸窘迫综合征的治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-7`, name: '猪肺磷脂(注射剂)', genericName: '猪肺磷脂', icon: 'rx', brief: '治疗和预防早产婴儿的呼吸窘迫综合征。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'ophthalmic-antiinfective') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '阿昔洛韦(滴眼剂)', genericName: '阿昔洛韦', icon: 'rx', brief: '单纯疱疹性角膜炎。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '更昔洛韦(眼用凝胶)', genericName: '更昔洛韦', icon: 'rx', brief: '单纯疱疹病毒性角膜炎。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '利巴韦林(滴眼剂)', genericName: '利巴韦林', icon: 'rx', brief: '单纯疱疹性角膜炎。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '羟苄唑(滴眼剂)', genericName: '羟苄唑', icon: 'rx', brief: '急性流行性出血性结膜炎。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '氯霉素(滴眼剂)', genericName: '氯霉素', icon: 'rx', brief: '结膜炎、沙眼、角膜炎、眼睑缘炎。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-6`, name: '红霉素(滴眼液剂)', genericName: '红霉素', icon: 'rx', brief: '眼部细菌感染（如结膜炎、角膜炎、麦粒肿），通过抑制细菌蛋白质合成，发挥抗菌消炎作用。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-7`, name: '金霉素(眼膏剂)', genericName: '金霉素', icon: 'rx', brief: '沙眼、结膜炎、脸缘炎及眼外部感染。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-8`, name: '利福平(滴眼剂)', genericName: '利福平', icon: 'rx', brief: '沙眼，结膜炎，角膜炎。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-9`, name: '庆大霉素(滴眼液剂)', genericName: '庆大霉素', icon: 'rx', brief: '结膜炎、眼脸炎、睑板腺炎', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-10`, name: '妥布霉素(滴眼液剂)', genericName: '妥布霉素', icon: 'otc', brief: '外眼及附属器敏感菌株感染的局部抗感染治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-11`, name: '林可霉素(滴眼液剂)', genericName: '林可霉素', icon: 'otc', brief: '敏感菌感染所致结膜炎，角膜炎等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-12`, name: '磺胺醋酰钠(滴眼液剂)', genericName: '磺胺醋酰钠', icon: 'rx', brief: '眼结膜炎、睑缘炎和沙眼。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-13`, name: '氧氟沙星(眼膏剂，滴眼剂)', genericName: '氧氟沙星', icon: 'otc', brief: '敏感菌感染所致结膜炎，角膜炎等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-14`, name: '左氧氟沙星(滴眼剂,眼用凝胶)', genericName: '左氧氟沙星', icon: 'otc', brief: '治疗眼睑炎、睑腺炎、泪囊炎、结膜炎、睑板腺炎、角膜炎以及用于眼科围手术期的无菌化疗法。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-15`, name: '环丙沙星(滴眼液剂，滴眼液)', genericName: '环丙沙星', icon: 'rx', brief: '由敏感菌引起的外眼部感染，如结膜炎等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-16`, name: '诺氟沙星(滴眼剂)', genericName: '诺氟沙星', icon: 'otc', brief: '敏感菌引起的结膜炎、角膜炎等，通过抑制细菌DNA旋转酶发挥抗菌消炎作用。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-17`, name: '氟康唑(滴眼剂)', genericName: '氟康唑', icon: 'rx', brief: '治疗白色念珠菌、烟曲霉菌、隐球菌及球孢子菌属等引起的真菌性角膜炎。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-18`, name: '那他霉素(滴眼剂)', genericName: '那他霉素', icon: 'otc', brief: '对本品敏感的微生物引起的真菌性眼脸炎、结膜炎和角膜炎，包括腐皮镰刀菌性角膜炎。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'ophthalmic-antiinflammatory') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '地塞米松(滴眼剂)', genericName: '地塞米松', icon: 'rx', brief: '虹膜睫状体炎、虹膜炎、角膜炎、过敏性结膜炎、眼脸炎、泪囊炎等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '可的松(滴眼剂，眼膏剂)', genericName: '可的松', icon: 'rx', brief: '虹膜睫状体炎、虹膜炎、角膜炎、过敏性结膜炎等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '氟米龙(滴眼剂)', genericName: '氟米龙', icon: 'rx', brief: '外眼部及前眼部的炎症性疾病。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '泼尼松龙(滴眼剂)', genericName: '泼尼松龙', icon: 'rx', brief: '短期治疗对类固醇敏感的眼部炎症。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '庆大霉素氟米龙(滴眼剂)', genericName: '庆大霉素氟米龙', icon: 'rx', brief: '对本品敏感的微生物引起的真菌性眼脸炎、结膜炎和角膜炎，包括腐皮镰刀菌性角膜炎。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-6`, name: '双氯芬酸钠(滴眼剂)', genericName: '双氯芬酸钠', icon: 'rx', brief: '1.治疗葡萄膜炎、角膜炎、巩膜炎，抑制角膜新生血管的形成，治疗眼内手术后、 激光滤帘成形术后或各种眼部损伤的炎症反应，抑制白内障手术中缩瞳反应。2.准分子激光角膜切削术后止痛及消炎。3.春季结膜炎、季节过敏性结膜炎等过敏性眼病，预防和治疗白内障及人工晶体术后炎症及黄斑囊样水肿，以及青光眼滤过术后促进滤过泡形成等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-7`, name: '普拉洛芬(滴眼剂)', genericName: '普拉洛芬', icon: 'rx', brief: '外眼及眼前节炎症的对症治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-8`, name: '溴芬酸钠(滴眼剂)', genericName: '溴芬酸钠', icon: 'rx', brief: '外眼部及前眼部的炎症性疾病的对症治疗法(结膜炎、巩膜炎、术后炎症)。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-9`, name: '吲哚美辛(滴眼剂)', genericName: '吲哚美辛', icon: 'rx', brief: '眼科手术及非手术因素引起的非感染性炎症的抗炎治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-10`, name: '妥布霉素地塞米松(滴眼液剂，滴眼液)', genericName: '妥布霉素地塞米松', icon: 'otc', brief: '1.眼科炎性病变及眼部表面的细菌感染或有感染危险的情况。2.眼睑、球结膜、 角膜、眼球前段组织及感染性结膜炎等炎性疾病。3.发生眼表感染危险大的部位和预计有大量细菌存在于眼部的潜在危险时。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'ophthalmic-glaucoma-miotics') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '毛果芸香碱(滴眼剂,眼用凝胶,片剂,注射剂)', genericName: '毛果芸香碱', icon: 'rx', brief: '1.滴眼液:急性闭角型青光眼，慢性闭角型青光眼，开角型青光眼，继发性青光眼等。检眼镜检查后可用本品滴眼缩瞳以抵消睫状肌麻痹剂或扩瞳药的作用。2.注射液: 开角型青光眼和急、慢性闭角型青光眼以及继发性闭角型青光眼；白内障人工晶状体植人手术中缩瞳；阿托品类药物的中毒对症治疗。3.片剂:头颈部肿瘤患者放疗后引发的口干症；药源性口干症；涎腺疾患性口干症。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '噻吗洛尔(滴眼剂)', genericName: '噻吗洛尔', icon: 'rx', brief: '1.原发性开角型青光眼。2.某些继发性青光眼，高眼压症，部分原发性闭角型青光眼以及其他药物及手术无效的青光眼，加用本品可进一步增强降眼压效果。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '倍他洛尔(滴眼剂)', genericName: '倍他洛尔', icon: 'rx', brief: '慢性开角型青光眼和(或)高眼压症患者的治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '卡替洛尔(滴眼剂)', genericName: '卡替洛尔', icon: 'rx', brief: '青光眼，高眼压症。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '左布诺洛尔(滴眼剂)', genericName: '左布诺洛尔', icon: 'rx', brief: '慢性开角型青光眼及高眼压症患者的眼压控制。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-6`, name: '乙酰唑胺(片剂)', genericName: '乙酰唑胺', icon: 'rx', brief: '各种类型青光眼。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-7`, name: '醋甲唑胺(片剂)', genericName: '醋甲唑胺', icon: 'rx', brief: '慢性开角型青光眼、继发性青光眼。也用于急性闭角型青光眼的术前治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-8`, name: '贝美前列素(滴眼剂)', genericName: '贝美前列素', icon: 'rx', brief: '降低开角型青光眼及高眼压症患者的眼压。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-9`, name: '拉坦前列素', genericName: '拉坦前列素', icon: 'rx', brief: '降低开角型青光眼和高眼压症患者升高的眼压。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-10`, name: '曲伏前列素(滴眼剂)', genericName: '曲伏前列素', icon: 'otc', brief: '降低开角型青光眼或高眼压症患者升高的眼压。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-11`, name: '布林佐胺(滴眼剂)', genericName: '布林佐胺(滴眼剂)', icon: 'otc', brief: '高眼压症，开角型青光眼，降低升高的眼压。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-12`, name: '溴莫尼定(滴眼剂)', genericName: '溴莫尼定(滴眼剂)', icon: 'rx', brief: '降低开角型青光眼及高眼压症患者的眼压。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'ophthalmic-mydriatics-cycloplegics') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '阿托品(眼膏剂,滴眼剂,眼用凝胶)', genericName: '毛果芸香碱', icon: 'rx', brief: '虹膜睫状体炎、检查眼底前的散瞳、验光配镜时屈光度检查前的散瞳。。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '托吡卡胺(滴眼液剂)', genericName: '托吡卡胺', icon: 'rx', brief: '散瞳和调节麻痹。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '复方托吡卡胺(滴眼液剂)', genericName: '托吡卡胺', icon: 'rx', brief: '散瞳和调节麻痹。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '奥洛他定(滴眼液剂)', genericName: '奥洛他定', icon: 'rx', brief: '治疗过敏性结膜炎的体征和症状。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '色甘酸钠(滴眼剂)', genericName: '色甘酸钠', icon: 'rx', brief: '预防春季过敏性结膜炎。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-6`, name: '酮替芬(滴眼液剂)', genericName: '酮替芬', icon: 'rx', brief: '过敏性结膜炎，通过抗组胺和稳定肥大细胞，缓解眼部瘙痒、红肿等过敏症状。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-7`, name: '依美斯汀(滴眼液剂)', genericName: '依美斯汀', icon: 'rx', brief: '暂时缓解过敏性结膜炎的体征和症状。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-8`, name: '吲哚菁绿(注射剂)', genericName: '吲哚菁绿', icon: 'rx', brief: '1.脉络膜血管造影，确定脉络膜疾病的位置。2.诊断肝硬化、肝纤维化、韧性肝炎、职业和药物中毒性肝病等各种肝脏疾病。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-9`, name: '荧光素钠(注射剂)', genericName: '荧光素钠', icon: 'rx', brief: '诊断性眼底和虹膜血管的荧光素血管造影检查。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-10`, name: '玻璃酸钠(滴眼液剂)', genericName: '玻璃酸钠', icon: 'otc', brief: '角结膜上皮损伤。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-11`, name: '普罗碘铵(滴眼剂)', genericName: '普罗碘铵(注射剂)', icon: 'otc', brief: '晚期肉芽肿或非肉芽肿性虹膜睫状体炎、视网膜脉络膜炎，眼底出血、玻璃体混浊、半陈旧性角膜白斑、斑翳，亦可作为视神经炎的辅助治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-12`, name: '环孢素(滴眼剂)', genericName: '环孢素', icon: 'rx', brief: '预防和治疗眼角膜移植术后的免疫排斥反应。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-13`, name: '他克莫司(滴眼剂)', genericName: '他克莫司', icon: 'otc', brief: '抗过敏治疗效果不明显的春季角结膜炎患者。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-14`, name: '羟苯磺酸(分散片，胶囊)', genericName: '羟苯磺酸', icon: 'otc', brief: '1.微血管病的治疗:糖尿病性微血管病变，微血管损伤。2.用于慢性静脉功能不全及其后遗症的辅助治疗。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-15`, name: '维生素A棕榈酸酯(眼用凝胶剂)', genericName: '维生素A棕榈酸酯', icon: 'rx', brief: '各种原因引起的干眼症，由于泪膜保护缺乏造成的结膜和角膜刺激症状。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-16`, name: '小牛血去蛋白提取物(眼用凝胶剂)', genericName: '小牛血去蛋白提取物', icon: 'otc', brief: '各种起因的角膜溃疡，角膜损伤，由碱或酸引起的角膜灼伤，大泡性角膜病变， 神经麻痹性角膜炎，角膜和结膜变性。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-17`, name: '重组牛碱性成纤维细胞生长因子(眼用凝胶剂)', genericName: '重组牛碱性成纤维细胞生长因子', icon: 'rx', brief: '角膜上皮缺损、溃疡、点状角膜病变等，促进角膜修复，加速愈合。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-18`, name: '重组人表皮生长因子(滴眼剂)', genericName: '重组人表皮生长因子', icon: 'otc', brief: '角膜上皮缺损、溃疡、干眼症及术后修复，通过促进角膜上皮细胞增殖加速愈合，改善眼表健康。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
    ];
  } else if (categoryId === 'otologic') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '林可霉素(滴耳剂)', genericName: '林可霉素', icon: 'rx', brief: '由革兰阳性细菌及厌氧菌引起的急、慢性化脓性中耳炎鼓膜已经穿孔者。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '氧氟沙星（滴耳剂）', genericName: '氧氟沙星', icon: 'rx', brief: '治疗敏感菌引起的中耳炎、外耳道炎、鼓膜炎。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '洛美沙星(滴耳剂)', genericName: '洛美沙星', icon: 'rx', brief: '中耳炎、外耳道炎、鼓膜炎。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '左氧氟沙星(滴耳剂)', genericName: '左氧氟沙星', icon: 'rx', brief: '治疗敏感菌引起的外耳道炎、中耳炎。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '环丙沙星(滴耳剂)', genericName: '环丙沙星', icon: 'rx', brief: '敏感菌所致的中耳炎、外耳道炎、鼓膜炎、乳突腔术后感染等。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'antidote') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '碘解磷定(注射剂)', genericName: '碘解磷定', icon: 'rx', brief: '解救多种有机磷酸酯类杀虫剂中毒。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '氯解磷定(注射剂)', genericName: '氯解磷定', icon: 'rx', brief: '解救多种有机磷酸酯类杀虫剂的中毒。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '复方氯解磷定(注射剂)', genericName: '复方氯解磷定', icon: 'rx', brief: '有机磷毒剂和有机磷农药中毒的解毒救治。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '二巯丙醇(注射剂)', genericName: '二巯丙醇', icon: 'rx', brief: '治疗砷、汞和金中毒，与依地酸钙钠合用治疗儿童急性铅脑病。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '二巯丙磺钠(注射剂)', genericName: '二巯丙磺钠', icon: 'rx', brief: '1.治疗汞中毒、砷中毒，为首选解毒药物。2.对有机汞有一定疗效。3.对资铋、铅、铜及锑化合物均有疗效。4.对锌、镉、钴、镍、钋等中毒也有解毒作用。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-6`, name: '二巯丁二钠(注射剂)', genericName: '二巯丁二钠', icon: 'rx', brief: '治疗锑、汞、砷、铅、铜等金属中毒及肝豆状核变性。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-7`, name: '二巯丁二酸(胶囊)', genericName: '二巯丁二酸', icon: 'rx', brief: '1.解救铅、汞、砷、镍、铜等金属中毒，对铅中毒疗效较好。2.用于治疗肝豆状核变性。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-8`, name: '氟马西尼(注射剂)', genericName: '氟马西尼', icon: 'rx', brief: '逆转全身麻醉手术后因使用苯二氮革类药物所致的中枢镇静和催眠。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-9`, name: '纳洛酮(注射剂)', genericName: '纳洛酮', icon: 'rx', brief: '1.阿片类药物复合麻醉药术后，拮抗该类药物所致的呼吸抑制，促使患者苏醒。 2.阿片类药物过量，完全或部分逆转阿片类药物引起的呼吸抑制。3.解救急性乙醇中毒。 4.急性阿片类药物过量的诊断。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-10`, name: '烯丙吗啡(注射剂)', genericName: '烯丙吗啡', icon: 'otc', brief: '1.吗啡、哌替啶等镇痛药逾量中毒。2.复合全麻结束时拮抗阿片受体激动药的残余作用，以恢复自主呼吸。3.吗啡类药是否成瘾的诊断。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-11`, name: '亚甲蓝(注射剂)', genericName: '亚甲蓝', icon: 'otc', brief: '对化学物亚硝酸盐、硝酸盐、苯胺、硝基苯、三硝基甲苯、苯醒、苯肼等和含有或产生芳香胺的药物引起的高铁血红蛋白血症有效。对急性氰化物中毒，能暂时延迟其毒性。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-12`, name: '硫代硫酸钠(注射剂)', genericName: '硫代硫酸钠', icon: 'rx', brief: '氰化物中毒，也可用于砷、汞、铅、铋、碘等中毒。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-13`, name: '亚硝酸钠(注射剂)', genericName: '亚硝酸钠', icon: 'otc', brief: '氰化物中毒。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-14`, name: '乙酰胺(注射剂)', genericName: '乙酰胺', icon: 'otc', brief: '氟乙酸胺、氟醋酸钠及甘氟中毒。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-15`, name: '鱼精蛋白(注射剂)', genericName: '鱼精蛋白', icon: 'rx', brief: '中和肝素过量引起的出血，如心脏手术、血液透析后，以及治疗自发性出血和纠正凝血功能异常。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-16`, name: '戊乙奎醚(注射剂)', genericName: '戊乙奎醚', icon: 'otc', brief: '1.麻醉前给药以抑制唾液腺和气道腺体分泌。2.有机磷毒物中毒急救治疗和中毒后期或胆碱酯酶老化后维持阿托品化。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-17`, name: '去铁胺(注射剂)', genericName: '去铁胺', icon: 'rx', brief: '1.治疗慢性铁负荷过重。2.治疗急性铁中毒。3.治疗晚期肾功能衰竭(持续透析)患者的慢性铝负荷过载。4.诊断铁或铝负荷过载。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-18`, name: '鱼肝油酸钠(注射剂)', genericName: '鱼肝油酸钠', icon: 'otc', brief: '作为血管硬化剂，用于血管瘤、静脉曲张、内痔、颞合关节病，也用于妇科、 外科等创面渗血和出血。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-19`, name: '亚叶酸钙(片剂，胶囊，注射剂)', genericName: '亚叶酸钙', icon: 'otc', brief: '1.叶酸拮抗剂(如甲氨蝶呤、乙氨嘧啶或甲氧苄啶等)的解毒剂。2.预防甲氨蝶呤过量或大剂量治疗后所引起的严重毒性作用。3.叶酸缺乏所引起的巨幼红细胞性贫血的治疗。4.与氟尿嘧啶合用，用于晚期结肠、直肠癌。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-20`, name: '美司钠(注射剂)', genericName: '美司钠', icon: 'rx', brief: '预防环磷酰胺、异环磷酰胺、氯磷酰胺等药物的泌尿道毒性。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-21`, name: '右丙亚胺(右雷佐生)(注射剂)', genericName: '右丙亚胺', icon: 'otc', brief: '接受阿霉素治疗累积量达300mg/m2的转移性乳腺癌患者。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  } else if (categoryId === 'nutrition') {
    mockDrugs = [
      { id: `drug-${categoryId}-1`, name: '肠内营养剂(粉剂)', genericName: '肠内营养剂', icon: 'rx', brief: '1.难于使用含有未消化态蛋白的经肠吸收营养剂的术后营养管理。2.对肠道内需净化的患者进行营养管理。3.刚刚手术之后的营养管理。4.消化系统异常病态时的营养管理。5.消化系统有特殊疾病的营养管理。6.适应高能输液困难时的营养管理。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-2`, name: '短肽型肠内营养剂(粉剂)', genericName: '短肽型肠内营养剂', icon: 'rx', brief: '1.代谢性胃肠道功能障碍:胰腺炎，感染性肠道疾病，放射性肠炎及化疗，肠瘘，短肠综合征，艾滋病病毒感染(艾滋病)。2.危重疾病:严重烧伤，创伤，脓毒症大手术后的恢复期。3.营养不良患者的手术前喂养。4.肠道准备。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-3`, name: '整蛋白型肠内营养剂(粉剂)', genericName: '整蛋白型肠内营养剂', icon: 'rx', brief: '1.畏食及其相关疾病。2.机械性胃肠道功能紊乱。3.危重疾病:大面积烧伤，创伤，脓毒血症，大手术后的恢复期。4.营养不良患者的手术前喂养。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-4`, name: '肠内营养混悬液I(TP)(口服混悬剂)', genericName: '肠内营养混悬液I(TP)', icon: 'rx', brief: '慢性阻塞性肺部疾病、呼吸衰竭、呼吸机依赖、囊性纤维化的营养支持。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-5`, name: '肠内营养混悬液(TPSPA)(口服混悬剂)', genericName: '肠内营养混悬液(TPSPA)', icon: 'rx', brief: '因危重疾病不能或不愿正常进食而不能满足机体营养需求的患者。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-6`, name: '肠内营养混悬液(TP-MCT)(口服混悬剂)', genericName: '肠内营养混悬液(TP-MCT)', icon: 'rx', brief: '有胃肠道功能或部分胃肠道功能而不能或不愿吃足够数量的常规食物以满足机体营养需求的肠内营养治疗的患者。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-7`, name: '肠内营养乳剂(TP-HE)(口服乳剂)`', genericName: '肠内营养乳剂(TP-HE)', icon: 'rx', brief: '用于需要高蛋白、高能量、易于消化的脂肪以及液体入量受限的患者。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-8`, name: '肠内营养乳剂(TPF-T)(口服乳剂)', genericName: '肠内营养乳剂(TPF-T)', icon: 'rx', brief: '用于癌症患者的肠内营养，还可用于对脂肪或-3脂肪酸需要量增高的患者。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-9`, name: '肠内营养混悬液', genericName: '肠内营养混悬液', icon: 'rx', brief: '用于有胃肠道功能或部分胃肠道功能而不能或不愿吃足够数量常规的食物以满足机体营养需求的肠内营养治疗的患者。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-10`, name: '肠内营养混悬液', genericName: '烯丙吗啡', icon: 'otc', brief: '有部分胃肠道功能，而不能或不愿进食足够数量常规食物以满足机体营养需求. 并且需要控制血糖水平的患者，主要适用人群为糖尿病患者。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-11`, name: '亚甲蓝(注射剂)', genericName: '亚甲蓝', icon: 'otc', brief: '对化学物亚硝酸盐、硝酸盐、苯胺、硝基苯、三硝基甲苯、苯醒、苯肼等和含有或产生芳香胺的药物引起的高铁血红蛋白血症有效。对急性氰化物中毒，能暂时延迟其毒性。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-12`, name: '硫代硫酸钠(注射剂)', genericName: '硫代硫酸钠', icon: 'rx', brief: '氰化物中毒，也可用于砷、汞、铅、铋、碘等中毒。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-13`, name: '亚硝酸钠(注射剂)', genericName: '亚硝酸钠', icon: 'otc', brief: '氰化物中毒。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-14`, name: '乙酰胺(注射剂)', genericName: '乙酰胺', icon: 'otc', brief: '氟乙酸胺、氟醋酸钠及甘氟中毒。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-15`, name: '鱼精蛋白(注射剂)', genericName: '鱼精蛋白', icon: 'rx', brief: '中和肝素过量引起的出血，如心脏手术、血液透析后，以及治疗自发性出血和纠正凝血功能异常。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-16`, name: '戊乙奎醚(注射剂)', genericName: '戊乙奎醚', icon: 'otc', brief: '1.麻醉前给药以抑制唾液腺和气道腺体分泌。2.有机磷毒物中毒急救治疗和中毒后期或胆碱酯酶老化后维持阿托品化。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-17`, name: '去铁胺(注射剂)', genericName: '去铁胺', icon: 'rx', brief: '1.治疗慢性铁负荷过重。2.治疗急性铁中毒。3.治疗晚期肾功能衰竭(持续透析)患者的慢性铝负荷过载。4.诊断铁或铝负荷过载。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-18`, name: '鱼肝油酸钠(注射剂)', genericName: '鱼肝油酸钠', icon: 'otc', brief: '作为血管硬化剂，用于血管瘤、静脉曲张、内痔、颞合关节病，也用于妇科、 外科等创面渗血和出血。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-19`, name: '亚叶酸钙(片剂，胶囊，注射剂)', genericName: '亚叶酸钙', icon: 'otc', brief: '1.叶酸拮抗剂(如甲氨蝶呤、乙氨嘧啶或甲氧苄啶等)的解毒剂。2.预防甲氨蝶呤过量或大剂量治疗后所引起的严重毒性作用。3.叶酸缺乏所引起的巨幼红细胞性贫血的治疗。4.与氟尿嘧啶合用，用于晚期结肠、直肠癌。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-20`, name: '美司钠(注射剂)', genericName: '美司钠', icon: 'rx', brief: '预防环磷酰胺、异环磷酰胺、氯磷酰胺等药物的泌尿道毒性。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] },
      { id: `drug-${categoryId}-21`, name: '右丙亚胺(右雷佐生)(注射剂)', genericName: '右丙亚胺', icon: 'otc', brief: '接受阿霉素治疗累积量达300mg/m2的转移性乳腺癌患者。', categoryId, isCommon: true, warnings: ['对本品过敏者禁用'] }
    ];
  }



  drugs.value = mockDrugs
};

onMounted(() => {
  loadDrugList();
});
</script>

<style scoped>
.custom-header {
  --background: linear-gradient(135deg, #ff4757 0%, #ff6b6b 100%);
  --color: white;
}

.app-title {
  font-weight: 600;
  font-size: 1.2rem;
}

.custom-content {
  --background: #f8f9fa;
}

.search-container {
  padding: 12px 16px 0;
}

.custom-searchbar {
  --background: white;
  --border-radius: 8px;
  --box-shadow: 0 4px 12px rgba(0, 0, 0, 0.08);
}

.container {
  padding: 16px;
}

.drug-list {
  width: 100%;
}

.drug-item {
  background-color: white;
  --background: white;
  border-radius: 12px;
  margin-bottom: 12px;
  padding: 12px 16px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.08);
  --inner-padding-end: 16px;
  transition: transform 0.2s ease, box-shadow 0.2s ease;
}

.drug-item:hover {
  transform: translateY(-2px);
  box-shadow: 0 6px 16px rgba(0, 0, 0, 0.12);
}

.drug-item:active {
  transform: scale(0.98);
  box-shadow: 0 2px 6px rgba(0, 0, 0, 0.06);
}

.drug-item-left {
  display: flex;
  align-items: center;
  flex: 1;
}

.drug-icon-small {
  width: 50px;
  height: 50px;
  background: linear-gradient(135deg, #9333ea 0%, #6366f1 100%);
  background-size: cover;
  background-position: center;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-right: 12px;
  flex-shrink: 0;
  box-shadow: 0 4px 8px rgba(147, 51, 234, 0.3);
}

.drug-item-icon {
  font-size: 24px;
  color: white;
}

.drug-item-info {
    flex: 1;
    min-width: 0;
  }

  .drug-name-row {
    display: flex;
    align-items: center;
    gap: 8px;
    margin-bottom: 4px;
  }

  .drug-item-name {
    font-size: 1.1rem;
    font-weight: 600;
    color: #2c3e50;
    margin: 0;
    flex: 1;
  }

  .common-badge {
    background: linear-gradient(135deg, #ff4757 0%, #ff6b6b 100%);
    color: white;
    font-size: 0.7rem;
    padding: 2px 8px;
    border-radius: 12px;
    font-weight: 500;
    box-shadow: 0 2px 4px rgba(255, 71, 87, 0.3);
  }

  .drug-item-category {
    font-size: 0.9rem;
    color: #5a6c7d;
    margin: 0 0 4px 0;
    font-weight: 500;
  }

  .drug-item-brief {
    font-size: 0.85rem;
    color: #6c757d;
    margin: 0 0 4px 0;
    display: -webkit-box;
    -webkit-line-clamp: 2;
    -webkit-box-orient: vertical;
    overflow: hidden;
    text-overflow: ellipsis;
  }

  .warning-badge {
    display: flex;
    align-items: center;
    gap: 4px;
    background-color: #fff3cd;
    color: #856404;
    padding: 4px 8px;
    border-radius: 4px;
    font-size: 0.75rem;
    width: fit-content;
    box-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);
  }

  .warning-icon {
    font-size: 1rem;
  }

  .forward-icon {
    font-size: 1.2rem;
    color: #bdc3c7;
    align-self: center;
  }

.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 40px 20px;
  text-align: center;
}

.empty-icon {
  font-size: 64px;
  color: #bdc3c7;
  margin-bottom: 16px;
}

.empty-text {
    color: #6c757d;
    font-size: 1rem;
  }

  /* 子类别信息卡片样式 */
  .subcategory-info-card {
    background: white;
    color: #2c3e50;
    border-radius: 12px;
    margin-bottom: 16px;
    box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
    border-left: 4px solid #667eea;
  }

  .subcategory-info-content {
    padding: 16px;
  }

  .subcategory-details {
    display: flex;
    flex-direction: column;
    gap: 8px;
  }
/* 药品类型名字体 */
  .subcategory-title-large {
    font-size: 2rem;
    font-weight: 700;
    margin: 0;
  }
/* 药品类型描述字体 */
  .subcategory-description {
    font-size: 1.3rem;
    color: #5a6c7d;
    margin: 0;
    line-height: 1.4;
  }

  .subcategory-meta {
    display: flex;
    align-items: center;
    gap: 16px;
    margin-top: 4px;
  }

  .drug-count {
    background-color: rgba(102, 126, 234, 0.1);
    color: #667eea;
    padding: 4px 12px;
    border-radius: 16px;
    font-size: 0.85rem;
    font-weight: 500;
  }

  /* 搜索排序区域样式 */
  .search-sort-container {
    background-color: white;
    --background: white;
    border-radius: 12px;
    padding: 12px 16px;
    margin-bottom: 16px;
    box-shadow: 0 4px 12px rgba(0, 0, 0, 0.08);
  }

  .search-container {
    padding: 0;
    margin-bottom: 12px;
  }

  .sort-options {
    border-top: 1px solid #f0f0f0;
    padding-top: 12px;
  }

  .custom-segment {
    --indicator-color: #667eea;
    width: 100%;
  }

  .segment-button {
    --color: #7f8c8d;
    --color-checked: #667eea;
    --background-checked: rgba(102, 126, 234, 0.1);
    font-weight: 500;
  }

/* 响应式设计 */
@media (max-width: 375px) {
  .search-container {
    padding: 8px 12px 0;
  }
  
  .container {
    padding: 12px;
  }
  
  .drug-item {
    padding: 10px 12px;
  }
  
  .drug-icon-small {
    width: 45px;
    height: 45px;
  }
  
  .drug-item-icon {
    font-size: 20px;
  }
  
  .drug-item-name {
    font-size: 1rem;
  }
  
  .drug-item-category {
    font-size: 0.85rem;
  }
  
  .drug-item-brief {
    font-size: 0.8rem;
  }
}

@media (min-width: 768px) {
  .container {
    max-width: 720px;
    margin: 0 auto;
  }
}

@media (min-width: 1024px) {
  .container {
    max-width: 960px;
  }
}
</style>