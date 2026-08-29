<template>
  <view class="page">
    <view v-if="loadError" class="load-error">{{ loadError }}</view>
    <view class="module-head"><view class="module-mark">+</view><view><view class="title">{{ meta.title }}</view><view class="muted">医链智盾业务服务</view></view></view>
    <view v-if="meta.notice" class="notice">{{ meta.notice }}</view>

    <template v-if="key==='emergency-assistant'">
      <view class="emergency-hero"><view class="agent-live"><i></i>AI 辅助急救模式</view><view class="emergency-title">急救患者智能分析</view><view>先识别高危信号，再辅助推荐医院。任何情况下都不要等待 AI 结果而延误拨打 120。</view></view>
      <view class="card emergency-form"><view class="field-label">患者主诉</view><textarea v-model="form.chiefComplaint" maxlength="1000" placeholder="描述症状、发生时间及变化，请勿填写身份证号"/><view class="vitals"><view><view class="field-label">血氧 SpO₂</view><input v-model="form.spo2" placeholder="例如 96%"/></view><view><view class="field-label">收缩压</view><input v-model="form.systolicBloodPressure" placeholder="例如 120"/></view></view><view class="field-label">急症类别</view><input v-model="form.emergencyCategory" placeholder="例如 胸痛、卒中、创伤"/><button class="emergency-button" :loading="busy" @click="analyzeEmergency">开始辅助分析</button></view>
      <view v-if="result" class="card emergency-result"><view :class="['risk-banner',result.call120?'critical':'attention']"><view><text>辅助分诊等级</text><b>{{result.triageLevel}}级 · {{result.risk}}</b></view><strong>{{result.call120?'立即拨打120':'尽快人工评估'}}</strong></view><view class="result-section"><b>分析依据</b><view v-if="result.redFlags?.length">红旗症状：{{result.redFlags.join('、')}}</view><view>建议科室：{{result.departmentHint}}</view></view><view class="action-row" v-for="action in result.recommendedActions" :key="action"><i>✓</i>{{action}}</view><view class="btn-row"><button v-if="auth.role==='DOCTOR'||auth.role==='NURSE'" class="recommend-button" :loading="recommending" @click="recommendEmergency">推荐接收医院</button><button v-if="auth.role==='DOCTOR'" class="recommend-button" :loading="reporting" @click="makeEmergencyReport">生成交接报告</button></view></view>
      <view v-if="recommendations.length" class="hospital-rail"><view v-for="hospital in recommendations" :key="hospital.id" class="hospital-card"><view class="hospital-rank">{{hospital.rank}}</view><b>{{hospital.name}}</b><text>{{hospital.explanation}}</text><small>待医生确认</small></view></view>
      <view v-if="reportText" class="card answer"><b>交接报告草稿（需人工确认）</b><view>{{reportText}}</view></view>
      <view class="ai-disclaimer">{{result?.disclaimer||'AI结果仅用于急救转诊辅助，不构成诊断或治疗意见；如有胸痛、呼吸困难、意识障碍等症状，请立即拨打120。'}}</view>
    </template>

    <template v-else-if="key==='ai'">
      <view class="danger">本功能仅提供辅助信息，不构成诊断或治疗建议。胸痛、呼吸困难、意识障碍等急症请立即拨打 120。</view>
      <view class="card chat-box">
        <view v-if="!chatMessages.length" class="chat-empty">
          <b>AI 医疗助手</b>
          <text>基于 RAG 检索增强，可连续追问转诊规范与诊疗参考问题。</text>
        </view>
        <view v-for="(m,i) in chatMessages" :key="i" :class="['chat-msg', m.role]">
          <view class="bubble">{{ m.content }}</view>
        </view>
        <view v-if="busy" class="chat-msg assistant"><view class="bubble typing">正在检索并生成…</view></view>
      </view>
      <view class="card form chat-input">
        <textarea v-model="form.question" placeholder="输入问题，支持连续追问（请勿填写身份证号）"/>
        <view class="btn-row">
          <button size="mini" :disabled="!chatMessages.length" @click="clearChat">清空对话</button>
          <button class="primary" :loading="busy" @click="askAi">发送</button>
        </view>
      </view>
    </template>

    <template v-else-if="key==='create-referral'">
      <view class="notice">仅医生可发起。患者、病历和接收机构必须来自已授权业务范围。</view>
      <view class="card form">
        <input v-model.number="form.patientId" type="number" placeholder="患者业务 ID"/>
        <input v-model.number="form.recordId" type="number" placeholder="已授权病历 ID"/>
        <picker :range="referralTypes" @change="form.referralType=referralTypes[$event.detail.value]"><view class="picker">转诊类型：{{form.referralType}}</view></picker>
        <textarea v-model="form.reason" placeholder="转诊原因"/><textarea v-model="form.diagnosis" placeholder="初步诊断"/>
        <button class="secondary" :loading="recommending" @click="previewHospitals">智能推荐医院</button>
        <view v-if="recommendations.length" class="hospital-rail compact"><view v-for="hospital in recommendations" :key="hospital.id" :class="['hospital-card', form.toHospitalId===hospital.id && 'picked']" @click="pickRecommended(hospital)"><view class="hospital-rank">{{hospital.rank||'荐'}}</view><b>{{hospital.name}}</b><text>{{hospital.explanation||'点击选用'}}</text></view></view>
        <picker :range="hospitals" range-key="name" @change="pickHospital"><view class="picker">{{selectedHospital?.name||'或手动选择接收医院'}}</view></picker>
        <button class="primary" :loading="busy" @click="createReferral">提交转诊申请</button>
      </view>
    </template>

    <template v-else-if="key==='reception'">
      <view class="notice">对已进入接诊环节的转诊单确认床位、科室与接诊医生，写入审计。</view>
      <view class="card form">
        <picker :range="items" range-key="orderNo" @change="pickReceptionOrder"><view class="picker">{{selectedOrder?.orderNo||'选择待接诊转诊单'}}</view></picker>
        <input v-model="form.bedNo" placeholder="床位号"/>
        <input v-model="form.departmentName" placeholder="接收科室"/>
        <input v-model="form.doctorName" placeholder="接诊医生"/>
        <textarea v-model="form.reason" placeholder="接诊备注（可选）"/>
        <button class="primary" :loading="busy" @click="confirmReception">确认接诊安排</button>
      </view>
      <data-list :items="items" empty="暂无待接诊转诊单"/>
    </template>

    <template v-else-if="key==='authorizations'">
      <view class="card form"><picker :range="hospitals" range-key="name" @change="pickHospital"><view class="picker">{{selectedHospital?.name||'选择授权医院'}}</view></picker><input v-model.number="form.recordId" type="number" placeholder="病历 ID（留空代表全部病历）"/><button class="primary" @click="createAuth">新增授权</button></view>
      <data-list :items="items" empty="暂无授权记录"><template #actions="{item}"><button v-if="item.status!=='REVOKED'" size="mini" @click="revoke(item.id)">撤销</button></template></data-list>
    </template>

    <template v-else-if="key==='staff'">
      <data-list :items="items" empty="暂无待审批人员"><template #actions="{item}"><button size="mini" @click="staff(item,true)">通过</button><button size="mini" class="reject" @click="staff(item,false)">拒绝</button></template></data-list>
    </template>

    <template v-else-if="key==='assignment'">
      <view class="card form">
        <input v-model.number="form.userId" type="number" placeholder="待指派用户 ID"/>
        <input v-model.number="form.departmentId" type="number" placeholder="目标科室 ID"/>
        <button class="primary" :loading="busy" @click="doAssign">指派到科室</button>
      </view>
      <data-list :items="items" empty="暂无待办/待指派记录"/>
    </template>

    <template v-else-if="key==='departments'">
      <view class="card form"><input v-model="form.name" placeholder="新科室名称"/><input v-model="form.code" placeholder="科室编码"/><button class="primary" @click="createDept">创建科室</button></view>
      <data-list :items="items" empty="暂无科室"><template #actions="{item}"><button size="mini" @click="dept(item,true)">启用</button><button size="mini" class="reject" @click="dept(item,false)">停用</button></template></data-list>
    </template>

    <template v-else-if="key==='hospitals'">
      <view class="card form" v-if="auth.role==='SUPERVISOR'"><input v-model="form.name" placeholder="医院名称"/><input v-model="form.code" placeholder="医院编码"/><button class="primary" @click="createHosp">登记医院</button></view>
      <data-list :items="items" empty="暂无医院"><template #actions="{item}"><button size="mini" @click="hospital(item,true)">批准</button><button size="mini" class="reject" @click="hospital(item,false)">拒绝</button></template></data-list>
    </template>

    <template v-else-if="key==='record-upload'">
      <view class="danger">AI 草稿仅供医生辅助，保存前必须由当前医生逐项核对。</view>
      <view class="card form"><input v-model.number="form.patientId" type="number" placeholder="患者业务 ID"/><picker :range="recordTypes" @change="form.recordType=recordTypes[$event.detail.value]"><view class="picker">病历类型：{{form.recordType}}</view></picker><textarea v-model="form.chiefComplaint" placeholder="主诉"/><button size="mini" @click="draft">AI 生成现病史草稿</button><textarea v-model="form.presentIllness" placeholder="现病史"/><textarea v-model="form.pastHistory" placeholder="既往史、手术史、过敏史"/><textarea v-model="form.examResult" placeholder="检查结果"/><textarea v-model="form.medication" placeholder="用药方案"/><textarea v-model="form.nursingAdvice" placeholder="护理与饮食建议"/><button class="primary" :loading="busy" @click="saveRecord">加密保存病历</button></view>
    </template>

    <template v-else-if="key==='records'">
      <data-list :items="items" empty="暂无病历"><template #actions="{item}">
        <button v-if="auth.role==='PATIENT'" size="mini" @click="viewOwnRecord(item)">查看内容</button>
        <button v-if="auth.role==='DOCTOR'" size="mini" @click="startSecureView(item)">双因子查看</button>
        <button size="mini" @click="showSignature(item)">查看摘要</button>
      </template></data-list>
      <view v-if="authSession" class="card form auth-flow">
        <b>双因子授权（文档流程演示）</b>
        <view class="muted">1.人脸核验 → 2.患者用挑战码生成签名 → 3.提交扫码授权</view>
        <view class="muted">会话：{{authSession.sessionId}}</view>
        <view class="challenge">挑战码：{{authSession.challenge}}</view>
        <button size="mini" :loading="busy" @click="copyChallenge">复制挑战码给患者</button>
        <button class="secondary" :loading="busy" @click="doFaceVerify">① 模拟人脸通过</button>
        <input v-model="form.challenge" placeholder="挑战码（应与上方一致）"/>
        <textarea v-model="form.sigA" placeholder="粘贴患者签名（授权二维码页生成）"/>
        <button class="primary" :loading="busy" @click="doScanAuth">② 提交扫码授权并解密</button>
      </view>
      <view v-if="recordDetail" class="card answer"><b>病历访问结果</b><view>{{recordDetail}}</view></view>
    </template>

    <template v-else-if="key==='appointments'">
      <data-list :items="items" empty="今日暂无预约"><template #actions="{item}"><button v-if="item.status==='WAITING'" size="mini" @click="appointment(item,'call')">叫号</button><button v-if="item.status==='CALLED'" size="mini" @click="appointment(item,'finish')">完成接诊</button></template></data-list>
    </template>

    <template v-else-if="['doctor-inpatient','inpatient'].includes(key)">
      <data-list :items="items" empty="暂无住院患者"><template #actions="{item}"><button size="mini" @click="openPatient(item)">医嘱与护理</button></template></data-list>
      <view v-if="selectedPatient" class="card form"><b>{{selectedPatient.patientName||'患者'}} · 业务记录</b><data-list :items="orders" empty="暂无医嘱"><template #actions="{item}"><button v-if="key==='inpatient'&&item.status==='PENDING'" size="mini" @click="orderAction(item,'execute')">执行</button><button v-if="key==='inpatient'&&item.status==='EXECUTED'" size="mini" @click="orderAction(item,'complete')">完成</button></template></data-list><data-list :items="nursing" empty="暂无护理记录"/><template v-if="key==='doctor-inpatient'"><input v-model="form.bedNo" placeholder="床位号"/><textarea v-model="form.content" placeholder="医嘱内容"/><button class="primary" @click="saveOrder">开具医嘱</button></template><template v-else><input v-model="form.bedNo" placeholder="床位号"/><textarea v-model="form.content" placeholder="护理措施、观察记录"/><input v-model="form.temperature" placeholder="体温"/><input v-model="form.bloodPressure" placeholder="血压"/><input v-model="form.heartRate" placeholder="心率"/><button class="primary" @click="saveNursing">录入护理记录</button></template></view>
    </template>

    <template v-else-if="key==='verify'">
      <view class="card form"><input v-model="form.idCard" maxlength="18" placeholder="身份证号（仅用于授权核验）"/><input v-model.number="form.patientId" type="number" placeholder="或输入患者业务 ID"/><button class="primary" @click="findPatient">查询患者</button><button class="secondary" :loading="busy" @click="verifyFaceMock">模拟人脸核验</button></view>
      <data-list :items="items" empty="请输入查询条件"/>
      <view class="notice">正式人脸比对需接入具备资质的身份服务；演示环境可走 mock 核验路径。</view>
    </template>

    <template v-else-if="key==='face'">
      <view class="danger">人脸特征仅用于授权确认。演示模式不会上传真实生物特征到外部服务。</view>
      <view class="card form">
        <input v-model="form.faceToken" placeholder="人脸特征令牌 / mock token"/>
        <button class="primary" :loading="busy" @click="registerFaceToken">注册人脸凭证</button>
        <button class="secondary" :loading="busy" @click="verifyOwnFace">校验本人人脸</button>
      </view>
      <view v-if="faceResult" class="card answer"><b>核验结果</b><view>{{faceResult}}</view></view>
    </template>

    <template v-else-if="key==='trace'">
      <view class="card form"><input v-model.number="form.targetRecordId" type="number" placeholder="目标病历 ID"/><textarea v-model="form.reason" placeholder="审计或纠纷溯源事由"/><button class="primary" @click="submitTrace">提交双人审批</button></view>
      <view class="card form"><input v-model="form.sigA" placeholder="签名 A（可链接性比对）"/><input v-model="form.sigB" placeholder="签名 B"/><button class="secondary" @click="runLinkability">检查可链接性</button></view>
      <data-list :items="items" empty="暂无溯源申请"><template #actions="{item}"><button v-if="item.status==='PENDING'" size="mini" @click="traceAct(item,'approve')">审批</button><button v-if="item.credentialValid" size="mini" @click="traceAct(item,'execute')">执行溯源</button></template></data-list>
      <view v-if="linkResult" class="card answer"><b>可链接性结果</b><view>{{linkResult}}</view></view>
    </template>

    <template v-else-if="key==='users'">
      <data-list :items="items" empty="暂无用户"><template #actions="{item}"><button size="mini" @click="toggle(item)">{{item.enabled===1?'禁用':'启用'}}</button></template></data-list>
    </template>

    <template v-else-if="key==='security'">
      <view class="card form"><input v-model="form.oldPassword" password placeholder="当前密码"/><input v-model="form.newPassword" password placeholder="新密码（至少 8 位）"/><input v-model="form.confirmPassword" password placeholder="确认新密码"/><button class="primary" @click="password">修改密码</button></view>
    </template>

    <template v-else-if="key==='qrcode'">
      <view class="notice">医生申请查看病历时会给出挑战码。患者在此输入挑战码并生成签名，交回医生完成「人脸 + 私钥签名」双因子授权。</view>
      <view class="card form"><input v-model="form.challenge" placeholder="医生挑战码"/><button class="primary" :loading="busy" @click="signQr">生成授权签名</button></view>
      <view v-if="signResult" class="card answer"><b>签名结果（复制给医生）</b><view>{{signResult}}</view><button size="mini" @click="copySign">复制签名</button></view>
      <view class="section-gap">我的转诊凭证</view>
      <view v-for="item in items" :key="item.id" class="card qr"><b>{{item.orderNo}}</b><image v-if="item.qrCode" :src="item.qrCode.startsWith('data:')?item.qrCode:`data:image/png;base64,${item.qrCode}`" mode="aspectFit"/><view>{{item.status}}</view><view class="muted">{{item.chainTxHash||''}}</view></view>
      <view v-if="!items.length" class="unavailable">暂无可展示的转诊凭证</view>
    </template>

    <template v-else-if="key==='blockchain'">
      <view class="btn-row block-actions"><button class="secondary" :loading="busy" @click="runBatchVerify">批量验签</button></view>
      <view class="card form"><input v-model="form.localHash" placeholder="本地 SM3 摘要"/><input v-model="form.chainHash" placeholder="链上摘要"/><button class="primary" @click="runCompareHash">哈希比对</button></view>
      <data-list :items="items" empty="暂无合约状态"/>
      <view v-if="chainResult" class="card answer"><b>链上校验结果</b><view>{{chainResult}}</view></view>
    </template>

    <template v-else-if="['coordination','monitor','audit','alerts','hospital','capacity','statistics','my-logs','transactions','ring'].includes(key)">
      <view v-if="key==='monitor'" class="btn-row block-actions"><button class="secondary" @click="loadBenchmark">刷新性能基准</button></view>
      <data-list :items="items" :empty="emptyText"/>
      <view v-if="benchmarkText" class="card answer"><b>性能基准</b><view>{{benchmarkText}}</view></view>
    </template>

    <view v-else class="card unavailable"><b>需要外部服务配置</b><view>{{meta.notice||'该能力依赖医院正式业务环境，当前未启用。'}}</view><view class="muted">系统不会使用模拟结果代替正式服务。</view></view>
  </view>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { api } from '../../api'
import DataList from '../../components/DataList.vue'
import { useAuthStore } from '../../stores/auth'

const key=ref(''),items=ref([]),hospitals=ref([]),selectedHospital=ref(null),selectedPatient=ref(null),selectedOrder=ref(null),orders=ref([]),nursing=ref([]),busy=ref(false),recommending=ref(false),reporting=ref(false),result=ref(null),recommendations=ref([]),loadError=ref(''),chatMessages=ref([]),reportText=ref(''),recordDetail=ref(''),faceResult=ref(''),signResult=ref(''),linkResult=ref(''),chainResult=ref(''),benchmarkText=ref(''),authSession=ref(null)
const auth=useAuthStore()
const referralTypes=['NORMAL','URGENT','EMERGENCY']
const recordTypes=['OUTPATIENT','INPATIENT','EMERGENCY']
const form=reactive({question:'',patientId:null,recordId:null,toHospitalId:null,referralType:'NORMAL',reason:'',diagnosis:'',name:'',code:'',recordType:'OUTPATIENT',chiefComplaint:'',spo2:'',systolicBloodPressure:'',emergencyCategory:'',presentIllness:'',pastHistory:'',examResult:'',medication:'',nursingAdvice:'',bedNo:'',content:'',temperature:'',bloodPressure:'',heartRate:'',idCard:'',targetRecordId:null,oldPassword:'',newPassword:'',confirmPassword:'',departmentName:'',doctorName:'',userId:null,departmentId:null,faceToken:'',challenge:'',sigA:'',sigB:'',localHash:'',chainHash:''})
const META={
  records:['病历中心','病历只展示当前登录身份有权访问的数据。'],authorizations:['授权管理','授权可以随时撤销。'],ai:['AI 医疗对话','AI 输出必须由医务人员复核。'],'emergency-assistant':['急救助手','AI仅提供辅助分诊与转诊建议，不能替代120和医务人员。'],
  'create-referral':['发起转诊','提交前可先智能推荐医院，再进入审批状态机。'],reception:['接诊确认','确认床位、科室与接诊医生。'],staff:['人员审批','仅审批本医院待审人员。'],assignment:['医生指派','将待审人员指派到具体科室。'],departments:['科室管理','仅管理当前医院科室。'],hospitals:['医院审批','监管人员审批入网医院。'],
  inpatient:['住院护理','展示当前护士业务范围内的在院患者。'],coordination:['转诊衔接','展示护理转诊任务。'],monitor:['转诊监管','展示脱敏监控指标。'],audit:['审计查询','完整审计仅限监管权限。'],alerts:['安全预警','展示当前监控异常。'],hospital:['医院概览','展示当前机构业务统计。'],capacity:['接诊负荷','展示科室当前待办。'],statistics:['科室统计','展示科室业务统计。'],verify:['患者核验','正式人脸核验需配置合规身份服务。'],
  'record-upload':['病历录入','病历保存时由服务端加密并进行完整性存证。'],appointments:['预约叫号','当日预约和接诊状态。'],'doctor-inpatient':['住院管理','医生开具医嘱并查看护理记录。'],qrcode:['授权二维码','展示转诊凭证并完成挑战码签名。'],ring:['环签名','查看本人 TLRS 签名及环成员状态。'],'my-logs':['个人审计','查看当前账号的操作记录。'],transactions:['链上交易','展示可信存证适配器返回的交易记录。'],trace:['溯源审批','敏感溯源必须双人交叉审批。'],users:['用户管理','账号启停会立即影响登录和接口访问。'],blockchain:['联盟链状态','展示合约及存证适配器状态，支持哈希比对。'],security:['安全设置','修改登录密码后应重新登录。'],
  face:['人脸核验','演示环境使用 mock token；正式环境需合规身份服务。'],map:['地图服务','尚未配置腾讯地图正式密钥。']
}
const meta=computed(()=>({title:META[key.value]?.[0]||'业务功能',notice:META[key.value]?.[1]||''}))
const emptyText=computed(()=>items.value.length?'':'暂无符合当前权限范围的数据')
onLoad(q=>{
  key.value=q.key||''
  if(key.value==='emergency-assistant'){
    uni.redirectTo({url:'/pages/emergency/index'})
  }
})
onMounted(load)

async function load(){
  try{
    loadError.value=''
    if(['create-referral','authorizations'].includes(key.value)){hospitals.value=await api.hospitals()}
    if(key.value==='records')items.value=auth.role==='PATIENT'?await api.myRecords():await api.allRecords()
    else if(key.value==='authorizations')items.value=await api.myAuthorizations()
    else if(key.value==='staff')items.value=await api.pendingStaff()
    else if(key.value==='departments')items.value=await api.allDepartments()
    else if(key.value==='hospitals')items.value=await api.allHospitals()
    else if(key.value==='qrcode')items.value=await api.myReferrals()
    else if(key.value==='appointments')items.value=await api.appointments()
    else if(key.value==='doctor-inpatient')items.value=await api.inpatientList()
    else if(key.value==='inpatient')items.value=await api.inpatients()
    else if(key.value==='coordination')items.value=await api.nurseTasks()
    else if(['monitor','alerts'].includes(key.value)){const x=await api.dashboardMonitor();items.value=normalize(x)}
    else if(['hospital','statistics'].includes(key.value)){const x=await api.dashboardStats();items.value=normalize(x)}
    else if(['capacity','assignment','reception'].includes(key.value))items.value=await api.pendingReferrals()
    else if(key.value==='audit')items.value=await api.supervisorLogs()
    else if(key.value==='my-logs')items.value=await api.myLogs()
    else if(key.value==='transactions')items.value=await api.transactions()
    else if(key.value==='trace')items.value=await api.traceRequests()
    else if(key.value==='users')items.value=await api.supervisorUsers()
    else if(key.value==='ring'){const [r,s]=await Promise.all([api.doctorRing(),api.doctorSignatures()]);items.value=[...normalize(r),...(s||[])]}
    else if(key.value==='blockchain')items.value=await api.contracts()
  }catch(e){items.value=[];loadError.value=e?.message||'业务数据加载失败，请确认本地后端已启动'}
}
function normalize(x){return Array.isArray(x)?x:Object.entries(x||{}).map(([name,value])=>({name,value:typeof value==='object'?JSON.stringify(value):value}))}
function pickHospital(e){selectedHospital.value=hospitals.value[Number(e.detail.value)];form.toHospitalId=selectedHospital.value?.id}
function pickRecommended(h){form.toHospitalId=h.id;selectedHospital.value=h;uni.showToast({title:`已选用 ${h.name}`,icon:'none'})}
function pickReceptionOrder(e){selectedOrder.value=items.value[Number(e.detail.value)]}
function clearChat(){chatMessages.value=[];result.value=null}

async function askAi(){
  const q=form.question.trim()
  if(!q)return uni.showToast({title:'请先描述问题',icon:'none'})
  chatMessages.value.push({role:'user',content:q})
  form.question=''
  busy.value=true
  try{
    const history=chatMessages.value.map(m=>({role:m.role,content:m.content}))
    const res=await api.aiChat(history)
    chatMessages.value.push({role:'assistant',content:res.answer||res.draft||String(res)})
  }catch(e){
    chatMessages.value.push({role:'assistant',content:e?.message||'回答失败，请稍后重试'})
  }finally{busy.value=false}
}

async function analyzeEmergency(){if(!form.chiefComplaint.trim())return uni.showToast({title:'请描述患者症状',icon:'none'});busy.value=true;try{result.value=await api.analyzeEmergency({chiefComplaint:form.chiefComplaint,emergencyCategory:form.emergencyCategory,vitals:{spo2:form.spo2,systolicBloodPressure:form.systolicBloodPressure}});recommendations.value=[];reportText.value='';if(result.value.call120)uni.showModal({title:'发现高危信号',content:'请立即拨打120，并由医务人员接管。不要等待AI结果。',showCancel:false})}finally{busy.value=false}}
async function recommendEmergency(){recommending.value=true;try{const x=await api.recommendEmergency({chiefComplaint:form.chiefComplaint,emergencyCategory:form.emergencyCategory,vitals:{spo2:form.spo2,systolicBloodPressure:form.systolicBloodPressure}});recommendations.value=x.recommended||x||[]}finally{recommending.value=false}}
async function makeEmergencyReport(){
  if(!result.value)return uni.showToast({title:'请先完成分析',icon:'none'})
  reporting.value=true
  try{
    const hospital=recommendations.value?.[0]
    const x=await api.generateEmergencyReport({
      chiefComplaint:form.chiefComplaint,
      aiAssessment:`${result.value.triageLevel}级 ${result.value.risk}；科室建议 ${result.value.departmentHint||'急诊医学科'}`,
      selectedHospital:hospital?.name||'待选定',
      handoffFacts:[...(result.value.redFlags||[]).map(f=>`红旗症状：${f}`),`分诊等级：${result.value.triageLevel}`],
      vitals:{spo2:form.spo2,systolicBloodPressure:form.systolicBloodPressure}
    })
    reportText.value=x.report||x.draft||JSON.stringify(x)
  }catch(e){reportText.value=e?.message||'报告生成失败'}
  finally{reporting.value=false}
}
async function previewHospitals(){if(!form.reason&&!form.diagnosis)return uni.showToast({title:'请先填写原因或诊断',icon:'none'});recommending.value=true;try{const x=await api.recommendReferral({patientId:form.patientId,recordId:form.recordId,referralType:form.referralType,reason:form.reason,diagnosis:form.diagnosis});recommendations.value=x.recommended||x||[];if(!recommendations.value.length)uni.showToast({title:'暂无推荐结果',icon:'none'})}finally{recommending.value=false}}
async function createReferral(){if(!form.patientId||!form.recordId||!form.toHospitalId||!form.reason)return uni.showToast({title:'请完整填写必填项',icon:'none'});busy.value=true;try{await api.createReferral({patientId:form.patientId,recordId:form.recordId,toHospitalId:form.toHospitalId,referralType:form.referralType,reason:form.reason,diagnosis:form.diagnosis});uni.showToast({title:'提交成功'});setTimeout(()=>uni.switchTab({url:'/pages/tasks/index'}),500)}finally{busy.value=false}}
async function confirmReception(){if(!selectedOrder.value)return uni.showToast({title:'请选择转诊单',icon:'none'});if(!form.bedNo||!form.departmentName||!form.doctorName)return uni.showToast({title:'请填写床位/科室/医生',icon:'none'});busy.value=true;try{await api.confirmReception(selectedOrder.value.id,{bedNo:form.bedNo,departmentName:form.departmentName,doctorName:form.doctorName,remark:form.reason});uni.showToast({title:'接诊已确认'});await load()}finally{busy.value=false}}
async function createAuth(){if(!selectedHospital.value)return uni.showToast({title:'请选择医院',icon:'none'});await api.createAuthorization({hospitalId:selectedHospital.value.id,recordId:form.recordId||null});await load();uni.showToast({title:'授权成功'})}
async function revoke(id){const r=await uni.showModal({title:'撤销授权',content:'撤销后医院将无法继续访问，确定吗？'});if(r.confirm){await api.revokeAuthorization(id);await load()}}
async function staff(item,approved){await api.approveStaff(item.id,{approved,departmentId:item.departmentId||null});await load()}
async function doAssign(){if(!form.userId||!form.departmentId)return uni.showToast({title:'请填写用户与科室',icon:'none'});busy.value=true;try{await api.assignStaff(form.userId,{departmentId:form.departmentId});uni.showToast({title:'指派成功'});await load()}finally{busy.value=false}}
async function dept(item,approved){await api.approveDepartment(item.id,approved);await load()}
async function hospital(item,approved){await api.approveHospital(item.id,approved);await load()}
async function createDept(){if(!form.name)return uni.showToast({title:'请输入科室名称',icon:'none'});await api.createDepartment({name:form.name,code:form.code});form.name='';form.code='';await load()}
async function createHosp(){if(!form.name)return uni.showToast({title:'请输入医院名称',icon:'none'});await api.createHospital({name:form.name,code:form.code});form.name='';form.code='';await load();uni.showToast({title:'已登记'})}
async function draft(){if(!form.chiefComplaint)return uni.showToast({title:'请填写主诉',icon:'none'});const x=await api.aiDraft(form.chiefComplaint);form.presentIllness=x.draft||''}
async function saveRecord(){if(!form.patientId||!form.chiefComplaint||!form.presentIllness||!form.pastHistory)return uni.showToast({title:'请填写必填病历项',icon:'none'});const content=JSON.stringify({chiefComplaint:form.chiefComplaint,presentIllness:form.presentIllness,pastHistory:form.pastHistory,examResult:form.examResult,medication:form.medication,nursingAdvice:form.nursingAdvice});await api.uploadRecord({patientId:form.patientId,recordType:form.recordType,content});uni.showToast({title:'病历已保存'})}
async function secureView(item){busy.value=true;recordDetail.value='';try{const session=await api.requestViewRecord(item.id);recordDetail.value=typeof session==='string'?session:JSON.stringify(session,null,2);uni.showToast({title:'已发起查看会话',icon:'none'})}catch(e){recordDetail.value=e?.message||'查看失败'}finally{busy.value=false}}
async function startSecureView(item){
  busy.value=true;recordDetail.value='';authSession.value=null
  try{
    const session=await api.requestViewRecord(item.id)
    authSession.value=session
    form.challenge=session.challenge||''
    form.sigA=''
    uni.showToast({title:'已生成挑战码',icon:'none'})
  }catch(e){recordDetail.value=e?.message||'申请失败'}
  finally{busy.value=false}
}
async function copyChallenge(){
  if(!authSession.value?.challenge)return
  uni.setClipboardData({data:String(authSession.value.challenge)})
}
async function doFaceVerify(){
  if(!authSession.value)return uni.showToast({title:'请先申请查看',icon:'none'})
  busy.value=true
  try{
    const userId=authSession.value.patientUserId||authSession.value.patientId
    await api.verifyFace(authSession.value.sessionId,{userId,faceImageBase64:'mock-face-token'})
    uni.showToast({title:'人脸已通过',icon:'none'})
  }catch(e){uni.showToast({title:e?.message||'人脸失败',icon:'none'})}
  finally{busy.value=false}
}
async function doScanAuth(){
  if(!authSession.value)return uni.showToast({title:'请先申请查看',icon:'none'})
  if(!form.sigA.trim())return uni.showToast({title:'请粘贴患者签名',icon:'none'})
  busy.value=true
  try{
    const data=await api.scanAuth(authSession.value.sessionId,{
      signature:form.sigA.trim(),
      challenge:form.challenge||authSession.value.challenge,
      patientId:String(authSession.value.patientId)
    })
    recordDetail.value=`解密成功\n完整性：${data.integrityVerified?'通过':'异常'}\n\n${data.content||''}`
    authSession.value=null
    uni.showToast({title:'授权完成',icon:'none'})
  }catch(e){recordDetail.value=e?.message||'授权失败'}
  finally{busy.value=false}
}
async function viewOwnRecord(item){busy.value=true;recordDetail.value='';try{const data=await api.viewMyRecord(item.id);const body=data.content||'';recordDetail.value=`类型：${data.recordType||'-'}\n时间：${data.createTime||'-'}\n完整性：${data.integrityVerified?'通过':'异常'}\n\n${body}`;uni.showToast({title:'已解密病历',icon:'none'})}catch(e){recordDetail.value=e?.message||'查看失败'}finally{busy.value=false}}
async function showSignature(item){try{const sig=await api.getRecordSignature(item.id);recordDetail.value=typeof sig==='string'?sig:JSON.stringify(sig,null,2)}catch(e){recordDetail.value=e?.message||'摘要获取失败'}}
async function appointment(item,action){await (action==='call'?api.callAppointment(item.id):api.finishAppointment(item.id));await load()}
async function openPatient(item){selectedPatient.value=item;const id=item.patientId;if(key.value==='doctor-inpatient'){[orders.value,nursing.value]=await Promise.all([api.inpatientOrders(id),api.nursingRecords(id)])}else{[orders.value,nursing.value]=await Promise.all([api.nurseOrders(id),api.nurseNursing(id)])}}
async function saveOrder(){if(!form.content)return uni.showToast({title:'请输入医嘱',icon:'none'});await api.createInpatientOrder({patientId:selectedPatient.value.patientId,bedNo:form.bedNo,content:form.content});await openPatient(selectedPatient.value)}
async function saveNursing(){if(!form.content)return uni.showToast({title:'请输入护理记录',icon:'none'});await api.createNursing({patientId:selectedPatient.value.patientId,bedNo:form.bedNo,content:form.content,temperature:form.temperature,bloodPressure:form.bloodPressure,heartRate:form.heartRate});await openPatient(selectedPatient.value)}
async function orderAction(item,action){await (action==='execute'?api.executeOrder(item.id):api.completeOrder(item.id));await openPatient(selectedPatient.value)}
async function findPatient(){if(!form.idCard&&!form.patientId)return uni.showToast({title:'请输入查询条件',icon:'none'});const x=await api.lookupPatient({idCard:form.idCard,patientId:form.patientId});items.value=x?[x]:[]}
async function verifyFaceMock(){if(!form.patientId&&!form.idCard)return uni.showToast({title:'请先查询患者',icon:'none'});busy.value=true;try{const x=await api.nurseVerifyFace({patientId:form.patientId,idCard:form.idCard,faceImageBase64:'mock-face-token'});faceResult.value=JSON.stringify(x);uni.showToast({title:'核验完成'})}catch(e){uni.showToast({title:e?.message||'核验失败',icon:'none'})}finally{busy.value=false}}
async function registerFaceToken(){if(!form.faceToken)return uni.showToast({title:'请输入人脸令牌',icon:'none'});busy.value=true;try{const x=await api.registerFace({faceImageBase64:form.faceToken});faceResult.value=JSON.stringify(x);uni.showToast({title:'注册成功'})}finally{busy.value=false}}
async function verifyOwnFace(){if(!form.faceToken)return uni.showToast({title:'请输入人脸令牌',icon:'none'});busy.value=true;try{const x=await api.verifyFaceDirect({faceImageBase64:form.faceToken});faceResult.value=JSON.stringify(x)}finally{busy.value=false}}
async function signQr(){if(!form.challenge)return uni.showToast({title:'请输入挑战码',icon:'none'});busy.value=true;try{const x=await api.signChallenge({challenge:form.challenge});signResult.value=typeof x==='string'?x:(x.signature||JSON.stringify(x))}finally{busy.value=false}}
function copySign(){if(!signResult.value)return;uni.setClipboardData({data:String(signResult.value)})}
async function submitTrace(){if(!form.targetRecordId||!form.reason)return uni.showToast({title:'请填写病历和事由',icon:'none'});await api.traceRequest({targetRecordId:form.targetRecordId,reason:form.reason});form.reason='';await load()}
async function traceAct(item,action){await (action==='approve'?api.approveTrace(item.id):api.executeTrace(item.id));await load()}
async function runLinkability(){if(!form.sigA||!form.sigB)return uni.showToast({title:'请填写两组签名',icon:'none'});const x=await api.checkLinkability({signatureA:form.sigA,signatureB:form.sigB});linkResult.value=JSON.stringify(x)}
async function runBatchVerify(){busy.value=true;try{const x=await api.batchVerify();chainResult.value=JSON.stringify(x)}finally{busy.value=false}}
async function runCompareHash(){if(!form.localHash||!form.chainHash)return uni.showToast({title:'请填写两侧摘要',icon:'none'});const x=await api.compareHash({localHash:form.localHash,chainHash:form.chainHash});chainResult.value=JSON.stringify(x)}
async function loadBenchmark(){try{const x=await api.getBenchmark();benchmarkText.value=JSON.stringify(x,null,2)}catch(e){benchmarkText.value=e?.message||'基准接口暂不可用'}}
async function toggle(item){const r=await uni.showModal({title:'账号状态确认',content:`确定${item.enabled===1?'禁用':'启用'}该账号？`});if(r.confirm){await api.toggleUser(item.id);await load()}}
async function password(){if(form.newPassword.length<8||form.newPassword!==form.confirmPassword)return uni.showToast({title:'新密码至少8位且两次一致',icon:'none'});await api.changePassword({oldPassword:form.oldPassword,newPassword:form.newPassword});uni.showToast({title:'修改成功，请重新登录'});setTimeout(()=>uni.reLaunch({url:'/pages/login/index'}),800)}
</script>

<style scoped>
.module-head{display:flex;align-items:center;gap:18rpx;margin-bottom:24rpx}.module-head .title{margin:0}.module-mark{width:74rpx;height:74rpx;border-radius:24rpx;background:linear-gradient(135deg,#99f6e4,#cffafe);color:#087f6d;display:flex;align-items:center;justify-content:center;font-size:40rpx;font-weight:700}.notice,.danger{padding:22rpx;border-radius:20rpx;margin-bottom:22rpx;line-height:1.65}.notice{background:#e9fbf7;color:#176b62;border-left:6rpx solid #2dd4bf}.danger{background:#fff7ed;color:#9a3412;border-left:6rpx solid #fb923c}.form input,.picker,.form textarea{background:#f7fcfb;border:1px solid #dcefeb;border-radius:18rpx;padding:22rpx;margin-bottom:18rpx;box-sizing:border-box}.form input:focus,.form textarea:focus{border-color:#2dd4bf}.form textarea{width:100%;height:180rpx}.form button:not(.primary):not(.secondary){color:#087f6d;background:#ecfdf5;border:0;border-radius:16rpx}.secondary{color:#087c70;background:#dff3ee;border:1rpx solid rgba(8,124,112,.12);border-radius:18rpx;margin-bottom:16rpx}.btn-row{display:flex;gap:12rpx;flex-wrap:wrap;margin-top:12rpx}.answer view{white-space:pre-wrap;line-height:1.75;margin-top:18rpx}.unavailable{line-height:1.8}.unavailable .muted{margin-top:16rpx}.reject{color:#b91c1c!important;background:#fff1f2!important}
.qr{text-align:center}.qr image{display:block;width:380rpx;height:380rpx;margin:24rpx auto}.qr view{color:#64748b}
.auth-flow b{display:block;margin-bottom:10rpx}.auth-flow .muted{margin:8rpx 0;line-height:1.5}.challenge{margin:12rpx 0;padding:14rpx;border-radius:14rpx;background:#eef7f4;color:#087c70;word-break:break-all}.section-gap{margin:18rpx 0 10rpx;font-weight:700;color:#17313a}
.chat-box{min-height:360rpx;max-height:620rpx;overflow-y:auto}.chat-empty{text-align:center;color:#617982;padding:60rpx 20rpx}.chat-empty b{display:block;color:#17313a;margin-bottom:12rpx;font-size:30rpx}.chat-msg{display:flex;margin-bottom:18rpx}.chat-msg.user{justify-content:flex-end}.bubble{max-width:78%;padding:18rpx 22rpx;border-radius:18rpx;line-height:1.65;font-size:26rpx;white-space:pre-wrap}.chat-msg.user .bubble{background:linear-gradient(135deg,#0d7c70,#43c6b0);color:#fff;border-bottom-right-radius:6rpx}.chat-msg.assistant .bubble{background:#f7fcfb;border:1rpx solid #dcefeb;color:#16323f;border-bottom-left-radius:6rpx}.typing{opacity:.7}.chat-input textarea{height:140rpx}
.emergency-hero{padding:32rpx;margin-bottom:22rpx;border-radius:30rpx;background:#123d42;color:#eafff9;box-shadow:0 22rpx 42rpx rgba(11,70,67,.20)}.agent-live{display:flex;align-items:center;gap:12rpx;font-size:22rpx;color:rgba(234,255,249,.68)}.agent-live i{width:14rpx;height:14rpx;border-radius:50%;background:#4ad9b5;box-shadow:0 0 0 8rpx rgba(74,217,181,.10)}.emergency-title{font-size:40rpx;font-weight:700;line-height:1.25;margin:24rpx 0 12rpx}.emergency-hero>view:last-child{font-size:24rpx;line-height:1.65;color:rgba(234,255,249,.68)}.field-label{margin:5rpx 4rpx 10rpx;font-size:24rpx;font-weight:500;color:#36545b}.vitals{display:grid;grid-template-columns:1fr 1fr;gap:16rpx}.emergency-button{background:#087c70;color:#f4fffc;border-radius:18rpx}.risk-banner{padding:22rpx;border-radius:20rpx;display:flex;align-items:center;justify-content:space-between}.risk-banner text,.risk-banner b{display:block}.risk-banner text{font-size:22rpx;opacity:.75}.risk-banner b{font-size:32rpx;margin-top:5rpx}.risk-banner strong{font-size:22rpx}.critical{background:#f8e6e3;color:#8f302c}.attention{background:#f8edda;color:#8d581d}.result-section{padding:22rpx 0;border-bottom:1rpx solid rgba(23,94,84,.09);line-height:1.7}.result-section b{display:block;margin-bottom:8rpx}.action-row{padding:14rpx 0;color:#405d64}.action-row i{display:inline-flex;align-items:center;justify-content:center;width:38rpx;height:38rpx;margin-right:12rpx;border-radius:12rpx;background:#dff3ee;color:#087c70;font-style:normal}.recommend-button{margin-top:14rpx;color:#087c70;background:#dff3ee;border:1rpx solid rgba(8,124,112,.12)}.hospital-rail{display:flex;gap:18rpx;overflow-x:auto;margin:0 -28rpx;padding:0 28rpx 12rpx}.hospital-rail.compact{margin:0 0 16rpx;padding:0}.hospital-card{flex:none;width:510rpx;padding:24rpx;border:1rpx solid rgba(23,94,84,.10);border-radius:24rpx;background:#f9fcfb;box-sizing:border-box}.hospital-card.picked{border-color:#087c70;box-shadow:0 0 0 2rpx rgba(8,124,112,.2)}.hospital-rank{width:50rpx;height:50rpx;border-radius:16rpx;background:#173f43;color:#f4fffc;display:flex;align-items:center;justify-content:center;font-weight:700;margin-bottom:16rpx}.hospital-card b,.hospital-card text,.hospital-card small{display:block}.hospital-card text{margin:12rpx 0;color:#617982;font-size:23rpx;line-height:1.6}.hospital-card small{color:#087c70}.ai-disclaimer{margin-top:22rpx;padding:20rpx;border-radius:18rpx;background:#edf3f2;color:#617982;font-size:22rpx;line-height:1.65}
.block-actions{margin-bottom:16rpx}
.load-error{padding:20rpx 22rpx;border-radius:18rpx;background:#fff1f2;color:#b91c1c;font-size:24rpx;line-height:1.55;margin-bottom:20rpx}
</style>
