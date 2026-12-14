<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import BottomNav from '@/components/BottomNav.vue'
import SiteHeader from '@/components/SiteHeader.vue'
import { elemeApi, type BackendPoints, type BackendPointsEntry } from '@/api/eleme'
import { getAuthToken } from '@/api/eleme'

const router = useRouter()
const points = ref<BackendPoints | null>(null)
const loading = ref(true)
const redeeming = ref(false)
const error = ref('')
const message = ref('')
const hasToken = computed(() => !!getAuthToken())
const canRedeem = computed(() => !!points.value && points.value.balance >= points.value.cost && !redeeming.value)

onMounted(() => { void loadPoints() })

async function loadPoints() {
  if (!hasToken.value) {
    loading.value = false
    error.value = '登录后查看积分并兑换纪念章'
    return
  }
  try {
    loading.value = true
    error.value = ''
    points.value = await elemeApi.getPoints()
  } catch (cause) {
    error.value = cause instanceof Error ? cause.message : '积分暂时无法加载，请稍后重试'
  } finally {
    loading.value = false
  }
}

async function redeem() {
  if (!hasToken.value) { router.push('/login'); return }
  if (!canRedeem.value) return
  try {
    redeeming.value = true
    error.value = ''
    message.value = ''
    await elemeApi.redeemPoints(crypto.randomUUID())
    message.value = '兑换成功！「外卖探索家」已加入你的纪念章收藏'
    await loadPoints()
  } catch (cause) {
    error.value = cause instanceof Error ? cause.message : '兑换失败，请稍后重试'
  } finally {
    redeeming.value = false
  }
}

function entryTitle(entry: BackendPointsEntry) {
  return ({ ORDER: '订单奖励', REDEEM: '兑换纪念章', EXPIRE: '积分过期' })[entry.type]
}
function formatDate(value: string) {
  const date = new Date(value)
  return Number.isNaN(date.getTime()) ? value : date.toLocaleString('zh-CN', { year: 'numeric', month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit' })
}
</script>

<template>
  <div class="page page--with-nav points-page">
    <SiteHeader title="积分中心" backable @back="router.back()" />
    <main class="points-content">
      <section class="points-balance">
        <div class="points-balance__label">我的积分</div>
        <div class="points-balance__number">{{ loading ? '—' : (points?.balance ?? 0) }}</div>
        <div class="points-balance__foot">每一份美味，都值得被记住</div>
        <div class="points-balance__spark">✦</div>
      </section>

      <section class="points-product">
        <div class="points-product__top">
          <div class="points-medal"><span>✦</span><small>ELE.ME</small></div>
          <div class="points-product__copy">
            <span class="points-product__eyebrow">DIGITAL BADGE</span>
            <h2>外卖探索家</h2>
            <p>专属电子纪念章，记录你的美食探索之旅</p>
          </div>
        </div>
        <div class="points-product__bottom">
          <span class="points-cost">{{ points?.cost ?? '—' }} <small>积分</small></span>
          <button class="primary-button points-redeem" :disabled="!canRedeem" @click="redeem">
            {{ redeeming ? '兑换中…' : (points && points.balance < points.cost ? '积分不足' : '立即兑换') }}
          </button>
        </div>
        <p class="points-product__note">兑换流水即为持有凭证 · 每次兑换消耗 {{ points?.cost ?? '—' }} 积分</p>
      </section>

      <p v-if="message" class="points-feedback points-feedback--success">{{ message }}</p>
      <div class="points-history">
        <div class="points-history__heading"><h2>积分明细</h2><span>{{ points?.entries.length ?? 0 }} 笔记录</span></div>
        <div v-if="loading" class="points-empty">正在加载积分明细…</div>
        <div v-else-if="error" class="points-empty">
          <p>{{ error }}</p><button v-if="!hasToken" class="points-link" @click="router.push('/login')">去登录</button><button v-else class="points-link" @click="loadPoints">重新加载</button>
        </div>
        <div v-else-if="!points?.entries.length" class="points-empty">还没有积分记录，完成订单即可获得积分</div>
        <div v-for="(entry, index) in points?.entries" :key="`${entry.reference}-${entry.createdAt}-${index}`" class="points-entry">
          <div class="points-entry__mark" :class="`points-entry__mark--${entry.type.toLowerCase()}`">{{ entry.type === 'ORDER' ? '＋' : entry.type === 'REDEEM' ? '徽' : '－' }}</div>
          <div class="points-entry__info"><strong>{{ entryTitle(entry) }}</strong><span>{{ formatDate(entry.createdAt) }}<template v-if="entry.reference"> · {{ entry.reference }}</template></span><small v-if="entry.expiresAt">有效期至 {{ formatDate(entry.expiresAt) }}</small></div>
          <b :class="{ 'points-entry__delta--minus': entry.delta < 0 }">{{ entry.delta > 0 ? '+' : '' }}{{ entry.delta }}</b>
        </div>
      </div>
    </main>
    <BottomNav />
  </div>
</template>

<style scoped>
.points-content{padding:16px 14px 28px}.points-balance{position:relative;overflow:hidden;padding:22px 22px 20px;border-radius:16px;color:#fff;background:linear-gradient(120deg,#0089dc,#27a8ed);box-shadow:0 8px 20px #0089dc2b}.points-balance__label{font-size:14px;opacity:.9}.points-balance__number{margin-top:7px;font-size:42px;font-weight:750;line-height:1.15;letter-spacing:.5px}.points-balance__foot{margin-top:12px;font-size:12px;opacity:.82}.points-balance__spark{position:absolute;right:20px;top:7px;color:#ffffff30;font-size:104px;line-height:1}.points-product,.points-history{margin-top:14px;padding:16px;border-radius:14px;background:#fff;box-shadow:0 2px 8px #00000008}.points-product__top{display:flex;align-items:center;gap:14px}.points-medal{width:76px;height:76px;flex:none;display:flex;flex-direction:column;align-items:center;justify-content:center;border-radius:50%;border:4px double #f3c56b;color:#7a5118;background:radial-gradient(circle,#fff7dc 35%,#f3d38b 36%,#dba94e 72%,#fff1c8 73%);box-shadow:inset 0 0 0 4px #fff8e7}.points-medal span{font-size:28px;line-height:1}.points-medal small{font-size:8px;font-weight:800;letter-spacing:1px}.points-product__copy{min-width:0}.points-product__eyebrow{color:#bb8b37;font-size:9px;font-weight:700;letter-spacing:1.5px}.points-product h2{margin:3px 0 5px;font-size:18px}.points-product__copy p{margin:0;color:#888;font-size:11px;line-height:1.5}.points-product__bottom{display:flex;align-items:center;justify-content:space-between;margin-top:17px;padding-top:13px;border-top:1px solid #f3f3f3}.points-cost{color:#ff7300;font-size:21px;font-weight:750}.points-cost small{font-size:12px;font-weight:500}.points-redeem{min-height:36px;padding:0 19px;font-size:13px}.points-product__note{margin:9px 0 0;color:#aaa;font-size:10px}.points-feedback{padding:10px 12px;margin:12px 0 0;border-radius:8px;font-size:12px}.points-feedback--success{color:#00804a;background:#e7f7ef}.points-history{padding:16px 14px}.points-history__heading{display:flex;align-items:center;justify-content:space-between;padding-bottom:11px;border-bottom:1px solid #f1f1f1}.points-history__heading h2{margin:0;font-size:16px}.points-history__heading span{color:#999;font-size:11px}.points-entry{display:flex;align-items:center;gap:10px;padding:13px 0;border-bottom:1px solid #f5f5f5}.points-entry:last-child{border-bottom:0}.points-entry__mark{width:34px;height:34px;flex:none;display:grid;place-items:center;border-radius:50%;background:#e9f6ff;color:#0089dc;font-weight:700}.points-entry__mark--redeem{color:#bc8b33;background:#fff5dd;font-size:12px}.points-entry__mark--expire{color:#999;background:#f3f3f3}.points-entry__info{min-width:0;flex:1;display:flex;flex-direction:column;gap:4px}.points-entry__info strong{font-size:13px;font-weight:600}.points-entry__info span,.points-entry__info small{overflow:hidden;color:#999;font-size:10px;text-overflow:ellipsis;white-space:nowrap}.points-entry>b{color:#00a862;font-size:15px}.points-entry>b.points-entry__delta--minus{color:#666}.points-empty{padding:28px 8px;color:#999;text-align:center;font-size:12px;line-height:1.7}.points-empty p{margin:0 0 8px}.points-link{color:#0089dc;font-size:12px}
</style>
