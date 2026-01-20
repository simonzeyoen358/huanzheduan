// 用户数据服务
export interface UserProfile {
  userId: string;
  name: string;
  phone: string;
  age: number;
  gender: string;
  idCard: string;
  idType: string;
  ethnicity: string;
  height: number;
  weight: number;
  bloodType: string;
  allergies: string;
  avatar: string;
  emergencyContact: {
    name: string;
    phone: string;
    relationship: string;
  };
  isRealNameVerified: boolean;
  realNameVerifiedTime?: string;
}

class UserDataService {
  private readonly STORAGE_KEY = 'patient_user_profile';
  private readonly listeners: Array<(profile: UserProfile) => void> = [];

  // 默认用户数据
  private defaultProfile: UserProfile = {
    userId: 'P2024001',
    name: '张患者',
    phone: '138****8888',
    age: 30,
    gender: '男',
    idCard: '330***********1234',
    idType: '身份证',
    ethnicity: '汉族',
    height: 175,
    weight: 70,
    bloodType: 'A型',
    allergies: '青霉素过敏',
    avatar: '/src/picture/user_avatar.png',
    emergencyContact: {
      name: '李女士',
      phone: '139****9999',
      relationship: '配偶'
    },
    isRealNameVerified: false
  };

  // 获取用户资料
  getUserProfile(): UserProfile {
    try {
      const data = localStorage.getItem(this.STORAGE_KEY);
      if (data) {
        const profile = JSON.parse(data);
        // 确保所有必需字段都存在
        return { ...this.defaultProfile, ...profile };
      }
      return this.defaultProfile;
    } catch (error) {
      console.error('获取用户资料失败:', error);
      return this.defaultProfile;
    }
  }

  // 保存用户资料
  saveUserProfile(profile: Partial<UserProfile>): void {
    try {
      const currentProfile = this.getUserProfile();
      const updatedProfile = { ...currentProfile, ...profile };
      localStorage.setItem(this.STORAGE_KEY, JSON.stringify(updatedProfile));
      console.log('用户资料已保存:', updatedProfile);
      
      // 通知所有监听器
      this.notifyListeners(updatedProfile);
    } catch (error) {
      console.error('保存用户资料失败:', error);
      throw new Error('保存用户资料失败');
    }
  }

  // 更新实名认证信息
  updateRealNameInfo(realNameData: {
    realName: string;
    idType: string;
    idNumber: string;
    ethnicity: string;
    mobile: string;
  }): void {
    
    // 更新基本信息
    const updatedProfile: Partial<UserProfile> = {
      name: realNameData.realName,
      idType: realNameData.idType,
      idCard: this.maskIdCard(realNameData.idNumber),
      ethnicity: realNameData.ethnicity,
      phone: this.maskPhone(realNameData.mobile),
      isRealNameVerified: true,
      realNameVerifiedTime: new Date().toISOString()
    };

    this.saveUserProfile(updatedProfile);
  }

  // 更新个人资料
  updateProfile(profileData: Partial<UserProfile>): void {
    this.saveUserProfile(profileData);
  }

  // 添加数据变化监听器
  addListener(listener: (profile: UserProfile) => void): void {
    this.listeners.push(listener);
  }

  // 移除数据变化监听器
  removeListener(listener: (profile: UserProfile) => void): void {
    const index = this.listeners.indexOf(listener);
    if (index > -1) {
      this.listeners.splice(index, 1);
    }
  }

  // 通知所有监听器
  private notifyListeners(profile: UserProfile): void {
    this.listeners.forEach(listener => {
      try {
        listener(profile);
      } catch (error) {
        console.error('通知监听器失败:', error);
      }
    });
  }

  // 掩码处理身份证号
  private maskIdCard(idCard: string): string {
    if (idCard.length < 8) return idCard;
    return idCard.substring(0, 3) + '*'.repeat(idCard.length - 7) + idCard.substring(idCard.length - 4);
  }

  // 掩码处理手机号
  private maskPhone(phone: string): string {
    if (phone.length < 7) return phone;
    return phone.substring(0, 3) + '****' + phone.substring(phone.length - 4);
  }

  // 清除用户数据
  clearUserData(): void {
    try {
      localStorage.removeItem(this.STORAGE_KEY);
      console.log('用户数据已清除');
    } catch (error) {
      console.error('清除用户数据失败:', error);
    }
  }

  // 检查是否已实名认证
  isRealNameVerified(): boolean {
    const profile = this.getUserProfile();
    return profile.isRealNameVerified;
  }

  // 获取实名认证状态
  getRealNameStatus(): {
    isVerified: boolean;
    verifiedTime?: string;
    name?: string;
  } {
    const profile = this.getUserProfile();
    return {
      isVerified: profile.isRealNameVerified,
      verifiedTime: profile.realNameVerifiedTime,
      name: profile.name
    };
  }
}

export const userDataService = new UserDataService();
