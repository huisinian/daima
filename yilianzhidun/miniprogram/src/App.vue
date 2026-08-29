<script>
import { useAuthStore } from './stores/auth'
export default {
  onLaunch() { useAuthStore().restore() },
  onShow() { useAuthStore().refreshTabBar() }
}
</script>

<style lang="scss">
/* finesse · register=h5 · morph=A-app-shell · A=porcelain+clinical-teal · B=700/400 · C=service-workbench · D=feedback-only · E=soft-medical · SOUL=6 SPECTACLE=2 DENSITY=7 */
page {
  --ink:#17313a;
  --ink-strong:#102b34;
  --muted:#617982;
  --faint:#8da0a6;
  --accent:#139b89;
  --accent-strong:#087c6e;
  --accent-soft:#e3f7f2;
  --surface:#fbfefd;
  --surface-raised:#f7fcfa;
  --line:rgba(23,94,84,.10);
  --danger:#a8423a;
  background:linear-gradient(180deg,#ebfaf6 0,#f5faf9 360rpx,#f3f7f7 100%);
  color:var(--ink);
  font-family:"PingFang SC","Hiragino Sans GB","Microsoft YaHei",system-ui,-apple-system,sans-serif;
  font-size:28rpx;
  font-weight:400;
  line-height:1.55;
  letter-spacing:.01em;
  -webkit-font-smoothing:antialiased;
  text-rendering:optimizeLegibility;
}
.page {
  min-height:100vh;
  padding:28rpx 28rpx calc(40rpx + env(safe-area-inset-bottom));
  box-sizing:border-box;
}
.card {
  background:var(--surface);
  border:1rpx solid var(--line);
  border-radius:26rpx;
  padding:28rpx;
  margin-bottom:22rpx;
  box-shadow:0 12rpx 34rpx rgba(20,78,70,.065);
}
.title {
  color:var(--ink-strong);
  font-size:40rpx;
  font-weight:700;
  line-height:1.25;
  letter-spacing:-.015em;
  margin-bottom:20rpx;
}
.muted { color:var(--muted); font-size:24rpx; line-height:1.55; }
.tag {
  display:inline-flex;
  align-items:center;
  min-height:40rpx;
  padding:2rpx 15rpx;
  border-radius:999rpx;
  background:var(--accent-soft);
  color:var(--accent-strong);
  font-size:22rpx;
  font-weight:500;
  box-sizing:border-box;
}
button {
  min-height:80rpx;
  border-radius:20rpx;
  font-family:inherit;
  font-size:27rpx;
  font-weight:600;
  letter-spacing:.01em;
  transition:transform 120ms ease,opacity 120ms ease,background-color 120ms ease;
}
button::after { border:0; }
button:active { transform:scale(.985); opacity:.88; }
button[disabled] { opacity:.46; }
button[size="mini"] { min-height:58rpx; line-height:58rpx; padding:0 22rpx; font-size:24rpx; }
.primary {
  min-height:88rpx;
  background:linear-gradient(135deg,#119b88,#20b8a3);
  color:#f8fffd;
  border:1rpx solid rgba(5,102,88,.12);
  border-radius:20rpx;
  box-shadow:0 10rpx 22rpx rgba(15,139,122,.17);
}
input,.picker,textarea {
  width:100%;
  color:var(--ink);
  background:#f5faf8;
  border:1rpx solid rgba(28,105,94,.13);
  border-radius:18rpx;
  box-sizing:border-box;
  font-family:inherit;
  font-size:27rpx;
  line-height:1.55;
  transition:border-color 120ms ease,box-shadow 120ms ease,background-color 120ms ease;
}
input,.picker { min-height:88rpx; padding:0 24rpx; }
textarea { min-height:190rpx; padding:22rpx 24rpx; }
input:focus,.picker:active,textarea:focus {
  background:#f9fdfc;
  border-color:rgba(19,155,137,.58);
  box-shadow:0 0 0 5rpx rgba(19,155,137,.08);
}
.form input,.form .picker,.form textarea { margin-bottom:20rpx; }
.form button { margin-top:8rpx; }
.danger,.notice {
  border:1rpx solid rgba(19,155,137,.10);
  border-radius:20rpx;
  line-height:1.65;
}
.empty { color:var(--faint)!important; font-size:26rpx; line-height:1.6; }
@media (prefers-reduced-motion:reduce) {
  button,input,.picker,textarea { transition-duration:.01ms!important; }
}
</style>
