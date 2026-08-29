const common = [{ path: '/dashboard', label: '工作首页', icon: 'HomeFilled' }]

const roleGroups = {
  PATIENT: [
    { label: '健康服务', items: [
      { path: '/patient/records', label: '我的病历', icon: 'Document' },
      { path: '/patient/referrals', label: '转诊追踪', icon: 'Connection' },
      { path: '/patient/qrcode', label: '授权二维码', icon: 'Picture' },
      { path: '/patient/authorizations', label: '病历授权', icon: 'Unlock' }
    ] },
    { label: '账户安全', items: [
      { path: '/patient/face-register', label: '身份核验', icon: 'UserFilled' },
      { path: '/patient/profile', label: '个人资料', icon: 'Setting' }
    ] }
  ],
  DOCTOR: [
    { label: '急救协同', items: [
      { path: '/ai-cockpit', label: 'AI 急救驾驶舱', icon: 'Cpu' },
      { path: '/doctor/records', label: '患者病历', icon: 'View' },
      { path: '/doctor/upload', label: '上传病历', icon: 'Upload' },
      { path: '/doctor/referral-create', label: '发起转诊', icon: 'Edit' },
      { path: '/doctor/pending', label: '接诊队列', icon: 'Clock' }
    ] },
    { label: '临床管理', items: [
      { path: '/doctor/appointments', label: '预约管理', icon: 'Bell' },
      { path: '/doctor/inpatient', label: '住院管理', icon: 'FirstAidKit' },
      { path: '/doctor/ring', label: '可信签名', icon: 'Key' }
    ] }
  ],
  NURSE: [
    { label: '今日工作', items: [
      { path: '/ai-cockpit', label: 'AI 急救驾驶舱', icon: 'Cpu' },
      { path: '/nurse/tasks', label: '任务队列', icon: 'Bell' },
      { path: '/nurse/patients', label: '患者核验', icon: 'UserFilled' },
      { path: '/nurse/inpatient', label: '住院护理', icon: 'FirstAidKit' },
      { path: '/nurse/coordination', label: '转诊交接', icon: 'Connection' },
      { path: '/nurse/logs', label: '操作记录', icon: 'Tickets' }
    ] }
  ],
  HOSPITAL_ADMIN: [
    { label: '机构工作', items: [
      { path: '/ai-cockpit', label: 'AI 急救驾驶舱', icon: 'Cpu' },
      { path: '/organization/manage', label: '组织与人员', icon: 'Setting' },
      { path: '/organization/referrals', label: '转诊审批', icon: 'Connection' }
    ] }
  ],
  DEPARTMENT_ADMIN: [
    { label: '科室工作', items: [
      { path: '/ai-cockpit', label: 'AI 急救驾驶舱', icon: 'Cpu' },
      { path: '/organization/referrals', label: '转诊审批', icon: 'Connection' }
    ] }
  ],
  SUPERVISOR: [
    { label: '监管态势', items: [
      { path: '/ai-cockpit', label: 'AI 急救驾驶舱', icon: 'Cpu' },
      { path: '/supervisor/transactions', label: '链上交易', icon: 'Link' },
      { path: '/supervisor/logs', label: '操作审计', icon: 'Tickets' },
      { path: '/supervisor/trace', label: '签名溯源', icon: 'Search' },
      { path: '/supervisor/users', label: '用户治理', icon: 'User' },
      { path: '/supervisor/monitor', label: '转诊监控', icon: 'DataLine' },
      { path: '/supervisor/blockchain', label: '联盟链节点', icon: 'Cpu' },
      { path: '/organization/manage', label: '医院组织审批', icon: 'Setting' }
    ] }
  ]
}

const pageMeta = {
  '/dashboard': ['工作首页', '聚焦当前角色最重要的转诊任务'],
  '/ai-cockpit': ['AI 急救驾驶舱', '分析病情、解释推荐并由医务人员确认'],
  '/patient/records': ['我的病历', '安全查看个人医疗资料'],
  '/patient/referrals': ['转诊追踪', '查看转诊进度与下一步行动'],
  '/patient/qrcode': ['授权二维码', '向医务人员提供限时病历授权'],
  '/patient/authorizations': ['病历授权', '管理访问范围和有效期'],
  '/patient/face-register': ['身份核验', '配置用于授权确认的身份信息'],
  '/patient/profile': ['个人资料', '维护基本信息与安全设置'],
  '/doctor/records': ['患者病历', '在授权范围内查看可信病历'],
  '/doctor/upload': ['上传病历', '补充转诊所需医疗材料'],
  '/doctor/referral-create': ['发起转诊', '完成评估、推荐与可信交接'],
  '/doctor/pending': ['接诊队列', '处理待接收和待补充病例'],
  '/doctor/appointments': ['预约管理', '协调患者就诊安排'],
  '/doctor/inpatient': ['住院管理', '查看入院与床位协同信息'],
  '/doctor/ring': ['可信签名', '管理转诊材料签名凭据'],
  '/nurse/tasks': ['任务队列', '处理今日核验与护理任务'],
  '/nurse/patients': ['患者核验', '确认患者身份与材料一致性'],
  '/nurse/inpatient': ['住院护理', '执行入院后的护理协同'],
  '/nurse/coordination': ['转诊交接', '完成转出与转入交接'],
  '/nurse/logs': ['操作记录', '查看本人护理操作记录'],
  '/organization/manage': ['组织与人员', '管理医院、科室与人员审批'],
  '/organization/referrals': ['转诊审批', '完成医院和科室分级审核'],
  '/supervisor/transactions': ['链上交易', '核验可信存证交易'],
  '/supervisor/logs': ['操作审计', '追踪关键访问与业务操作'],
  '/supervisor/trace': ['签名溯源', '核验签名主体与审批证据'],
  '/supervisor/users': ['用户治理', '管理平台用户与风险状态'],
  '/supervisor/monitor': ['转诊监控', '发现超时、退回与异常流转'],
  '/supervisor/blockchain': ['联盟链节点', '查看节点和适配器运行状态']
}

export function getNavigationGroups(role) {
  return [{ label: '总览', items: common.map(item => ({ ...item })) }, ...(roleGroups[role] || [])]
}

export function getPageMeta(path) {
  const [title = '可信急救工作台', description = '医疗转诊业务协同'] = pageMeta[path] || []
  return { title, description }
}
