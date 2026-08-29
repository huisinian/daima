export const ROLE_NAMES = {
  PATIENT:'患者', DOCTOR:'医生', NURSE:'护士', HOSPITAL_ADMIN:'医院管理员',
  DEPARTMENT_ADMIN:'科室管理员', SUPERVISOR:'监管人员'
}

export const WORKBENCH = {
  PATIENT:[
    ['急救智能体','emergency-assistant'],
    ['挂号预问诊','appoint'],
    ['上传报告','upload'],
    ['转诊凭证','voucher'],
    ['我的转诊','referrals'],
    ['我的病历','records'],
    ['授权签名','qrcode'],
    ['人脸核验','face']
  ],
  DOCTOR:[
    ['急救智能体','emergency-assistant'],
    ['转诊待办','tasks'],
    ['发起转诊','create-referral'],
    ['接诊确认','reception'],
    ['病历查询','records'],
    ['病历录入','record-upload'],
    ['预约叫号','appointments'],
    ['住院管理','doctor-inpatient'],
    ['环签名','ring']
  ],
  NURSE:[
    ['护理任务','tasks'],
    ['患者核验','verify'],
    ['住院护理','inpatient'],
    ['转诊衔接','coordination'],
    ['急救协同','emergency-assistant'],
    ['个人审计','my-logs']
  ],
  HOSPITAL_ADMIN:[
    ['转诊审核','tasks'],
    ['接诊确认','reception'],
    ['人员审批','staff'],
    ['科室管理','departments'],
    ['医院概览','hospital'],
    ['个人审计','my-logs']
  ],
  DEPARTMENT_ADMIN:[
    ['科室审核','tasks'],
    ['接诊确认','reception'],
    ['医生指派','assignment'],
    ['接诊负荷','capacity'],
    ['科室统计','statistics'],
    ['个人审计','my-logs']
  ],
  SUPERVISOR:[
    ['医院审批','hospitals'],
    ['转诊监管','monitor'],
    ['审计查询','audit'],
    ['安全预警','alerts'],
    ['链上交易','transactions'],
    ['溯源审批','trace'],
    ['用户管理','users'],
    ['联盟链状态','blockchain']
  ]
}

export const TASK_ACTIONS = {
  HOSPITAL_ADMIN:{SUBMITTED:[['HOSPITAL_APPROVE','医院通过'],['RETURN','退回'],['REQUEST_SUPPLEMENT','补充材料']]},
  DEPARTMENT_ADMIN:{HOSPITAL_APPROVED:[['DEPARTMENT_APPROVE','科室通过'],['RETURN','退回'],['REQUEST_SUPPLEMENT','补充材料']]},
  DOCTOR:{DEPARTMENT_APPROVED:[['ACCEPT','接收']],REASSIGNED:[['ACCEPT','接收']],ACCEPTED:[['START','开始执行']],IN_EXECUTION:[['COMPLETE','完成']],RETURNED:[['RESUBMIT','重新提交']],SUPPLEMENT_REQUIRED:[['RESUBMIT','材料已补充，重新提交']]},
  PATIENT:{SUBMITTED:[['CANCEL','取消']],RETURNED:[['CANCEL','取消']],SUPPLEMENT_REQUIRED:[['CANCEL','取消']]}
}
