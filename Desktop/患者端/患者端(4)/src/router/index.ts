import { createRouter, createWebHistory } from "@ionic/vue-router";
import { RouteRecordRaw } from "vue-router";
import TabsPage from "../views/TabsPage.vue"

const routes: Array<RouteRecordRaw> = [
  {
    path: "/",
    redirect: "/login"
  },
  {
    path: "/login",
    component: () => import("@/views/LoginPage.vue")
  },
  {
    path: "/realname",
    component: () => import("@/views/RealnamePage.vue")
  },
  {
    path: "/questionnaire",
    component: () => import("@/views/QuestionnairePage.vue")
  },
  {
    path: "/test",
    component: () => import("@/views/TestPage.vue")
  },
  {
    path: "/tabs/",
    component: TabsPage,
    children: [
      {
        path: "",
        redirect: "/tabs/home"
      },
      {
        path: "home",
        component: () => import("@/views/patient/HomePage.vue")
      },
      {
        path: "help-order",
        component: () => import("@/views/patient/HelpOrderPage.vue")
      },
      {
        path: "prescription",
        component: () => import("@/views/patient/PrescriptionPage.vue")
      },
      {
        path: "profile",
        component: () => import("@/views/patient/ProfilePage.vue")
      }
    ]
  },
  {
    path: "/medication-reminder",
    component: () => import("@/views/patient/MedicationReminderPage.vue")
  },
  {
    path: "/medication-record",
    component: () => import("@/views/patient/MedicationRecordPage.vue")
  },
  {
    path: "/rational-medication",
    component: () => import("@/views/patient/RationalMedicationPage.vue")
  },
  {
    path: "/medication-consultation",
    component: () => import("@/views/patient/MedicationConsultationPage.vue")
  },
  {
    path: "/drug-detail/:id",
    component: () => import("@/views/patient/DrugDetailPage.vue")
  },
  {
    path: "/drug-category",
    component: () => import("@/views/patient/DrugCategoryPage.vue")
  },
  {
    path: "/drug-category/:id",
    component: () => import("@/views/patient/DrugCategoryPage.vue")
  },
  {
    path: "/drug-list/:id",
    component: () => import("@/views/patient/DrugListPage.vue")
  },
  {
    path: "/ai-assistant",
    component: () => import("@/views/patient/AiAssistantPage.vue")
  }
]

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes
})

export default router