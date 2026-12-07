<template>
  <div ref="navSearchArea" class="nav-search-center" :style="navSearchStyle">
    <div class="avatar-wrapper-search" :class="{ 'ai-enabled': fullSearchAiExpand }">
      <span class="nav-search-ring" aria-hidden="true"></span>
      <span class="nav-search-glow" aria-hidden="true"></span>
      <span class="nav-search-fill" aria-hidden="true"></span>
      <i class="el-icon-menu nav-search-prefix" aria-hidden="true"></i>
      <input
        v-model="navKeyword"
        class="avatar-wrapper-content"
        type="text"
        :placeholder="$route.name === 'fullSearch' ? '全文检索，多个关键词用逗号分隔' : '搜索菜单或全文检索'"
        role="combobox"
        aria-autocomplete="list"
        aria-controls="nav-menu-suggestions"
        :aria-expanded="showMenuSuggestions ? 'true' : 'false'"
        :aria-activedescendant="showMenuSuggestions && menuNavigated ? `nav-menu-option-${activeMenuIndex}` : null"
        @input="handleNavKeywordInput"
        @focus="handleNavSearchFocus"
        @keyup.enter="handleNavEnter"
        @keydown.down.prevent="moveMenuActive(1)"
        @keydown.up.prevent="moveMenuActive(-1)"
        @keydown.esc="closeMenuSuggestions"
      />
      <button
        v-if="$route.name === 'fullSearch'"
        type="button"
        class="nav-ai-toggle"
        :class="{ active: fullSearchAiExpand }"
        :aria-pressed="fullSearchAiExpand ? 'true' : 'false'"
        :title="fullSearchAiExpand ? 'AI 扩词已开启，点击关闭' : '点击开启 AI 扩词'"
        @click="toggleFullSearchAi"
      >
        <span class="ai-dot"></span>
        <span class="ai-label">AI 扩词</span>
      </button>
      <i class="el-icon-search avatar-wrapper-icon" title="全文检索" @click="navSearch"></i>
      <div v-if="navAiCloseTipVisible" class="nav-ai-close-tip" role="status">
        <i class="el-icon-info"></i>
        <span>已关闭，组合检索不再自动开启</span>
      </div>
    </div>
    <div v-if="showMenuSuggestions" id="nav-menu-suggestions" class="nav-menu-suggestions" role="listbox">
      <div class="nav-menu-suggestions-title">
        <span>菜单快捷入口</span>
        <span class="nav-menu-header-meta">
          <span class="nav-menu-keyboard-hint">↑↓ 选择 · Enter 打开</span>
          <span v-if="menuSuggestions.length" class="nav-menu-count">{{ menuSuggestions.length }}</span>
        </span>
      </div>
      <div v-if="menuSuggestions.length" class="nav-menu-options">
        <button
          v-for="(item, index) in menuSuggestions"
          :id="`nav-menu-option-${index}`"
          :key="item.key"
          type="button"
          class="nav-menu-option"
          :class="{ 'is-active': menuNavigated && activeMenuIndex === index }"
          role="option"
          :aria-selected="menuNavigated && activeMenuIndex === index ? 'true' : 'false'"
          @mousedown.prevent="openMenuSuggestion(item)"
          @mouseenter="selectMenuOption(index)"
        >
          <span class="nav-menu-option-icon">
            <svg-icon v-if="item.icon" :icon-class="item.icon" />
            <i v-else class="el-icon-menu"></i>
          </span>
          <span class="nav-menu-option-text">
            <span class="nav-menu-option-title">
              <span v-for="(part, partIndex) in menuTextParts(item.title)" :key="partIndex" :class="{ 'is-match': part.matched }">{{ part.text }}</span>
            </span>
            <span v-if="item.parents.length" class="nav-menu-option-path">
              <span v-for="(part, partIndex) in menuTextParts(item.parents.join(' / '))" :key="partIndex" :class="{ 'is-match': part.matched }">{{ part.text }}</span>
            </span>
          </span>
          <i class="el-icon-right nav-menu-option-arrow"></i>
        </button>
      </div>
      <div v-else class="nav-menu-empty">未找到匹配菜单，可尝试全文检索</div>
      <div v-if="menuSuggestions.length > 8" class="nav-menu-result-note">
        共 {{ menuSuggestions.length }} 条，滚动查看全部<span v-if="menuSuggestions.length > 20">，继续输入可缩小范围</span>
      </div>
      <button type="button" class="nav-menu-fullsearch" @mousedown.prevent="navSearch">
        <i class="el-icon-search"></i>
        <span>按 Enter 查看“{{ navKeyword.trim() }}”的全文检索结果</span>
      </button>
    </div>
  </div>
</template>

<script>
import path from 'path'
import { isExternal } from '@/utils/validate'

function normalizeMenuQuery(query) {
  if (!query) return {}
  if (typeof query === 'object') return query
  try {
    return JSON.parse(query) || {}
  } catch (e) {
    return {}
  }
}

function collectMenuItems(routes, basePath = '/', parents = [], inheritedIcon = '') {
  const items = []
  ;(routes || []).forEach(route => {
    if (!route || route.hidden) return
    const routePath = route.path || ''
    const fullPath = isExternal(routePath)
      ? routePath
      : isExternal(basePath) ? basePath : path.resolve(basePath || '/', routePath)
    const title = route.meta && route.meta.title ? String(route.meta.title) : ''
    const icon = route.meta && route.meta.icon ? route.meta.icon : inheritedIcon
    const trail = title ? parents.concat(title) : parents
    const children = (route.children || []).filter(child => child && !child.hidden)
    if (children.length) {
      children.forEach(child => items.push(...collectMenuItems([child], fullPath, trail, icon)))
    } else if (title && fullPath && fullPath !== '/') {
      items.push({
        key: `${fullPath}|${title}`,
        title,
        parents: parents.slice(),
        path: fullPath,
        icon,
        query: normalizeMenuQuery(route.query)
      })
    }
  })
  return items
}

function isSubsequence(keyword, title) {
  let index = 0
  for (const char of title) {
    if (char === keyword[index]) index += 1
    if (index === keyword.length) return true
  }
  return keyword.length === 0
}

function menuMatchScore(item, keyword) {
  const title = item.title.toLowerCase()
  const fullText = item.parents.concat(item.title).join(' ').toLowerCase()
  if (title === keyword) return 0
  if (title.startsWith(keyword)) return 1
  if (title.includes(keyword)) return 2
  if (fullText.includes(keyword)) return 3
  if (isSubsequence(keyword, title)) return 4
  return -1
}

export default {
  name: 'NavbarSearch',
  data() {
    return {
      navKeyword: '',
      navSearchStyle: {},
      fullSearchAiExpand: false,
      navAiCloseTipVisible: false,
      showMenuSuggestions: false,
      activeMenuIndex: 0,
      menuNavigated: false
    }
  },
  computed: {
    menuItems() {
      return collectMenuItems(this.$store.state.permission.sidebarRouters)
    },
    menuSuggestions() {
      const keyword = this.navKeyword.trim().toLowerCase()
      if (!keyword) return []
      return this.menuItems
        .map(item => ({ item, score: menuMatchScore(item, keyword) }))
        .filter(result => result.score >= 0)
        .sort((a, b) => a.score - b.score || a.item.title.length - b.item.title.length)
        .map(result => result.item)
    }
  },
  watch: {
    $route(to) {
      this.closeMenuSuggestions()
      this.navAiCloseTipVisible = false
      if (to.name !== 'fullSearch') this.fullSearchAiExpand = false
    }
  },
  mounted() {
    document.addEventListener('click', this.handleNavClickOutside)
    this.$root.$on('full-search-state-changed', this.syncFullSearchState)
    this.$nextTick(this.initNavSearchLayout)
  },
  beforeDestroy() {
    if (this._navSearchResizeObserver) this._navSearchResizeObserver.disconnect()
    clearTimeout(this._navAiCloseTipTimer)
    window.removeEventListener('resize', this.updateNavSearchLayout)
    document.removeEventListener('click', this.handleNavClickOutside)
    this.$root.$off('full-search-state-changed', this.syncFullSearchState)
  },
  methods: {
    initNavSearchLayout() {
      const navbar = this.$el.closest('.navbar')
      if (!navbar) return
      this._navbar = navbar
      this._navSearchLogo = navbar.querySelector('.sidebar-logo-link-box')
      this._navSearchRightMenu = navbar.querySelector('.right-menu')
      if (!this._navSearchLogo || !this._navSearchRightMenu) return
      if (typeof ResizeObserver !== 'undefined') {
        this._navSearchResizeObserver = new ResizeObserver(this.updateNavSearchLayout)
        this._navSearchResizeObserver.observe(navbar)
        this._navSearchResizeObserver.observe(this._navSearchLogo)
        this._navSearchResizeObserver.observe(this._navSearchRightMenu)
      }
      window.addEventListener('resize', this.updateNavSearchLayout)
      this.updateNavSearchLayout()
    },
    updateNavSearchLayout() {
      if (!this._navbar || !this._navSearchLogo || !this._navSearchRightMenu) return
      const navbarRect = this._navbar.getBoundingClientRect()
      const logoRect = this._navSearchLogo.getBoundingClientRect()
      const rightRect = this._navSearchRightMenu.getBoundingClientRect()
      const left = Math.max(0, logoRect.right - navbarRect.left + 12)
      const right = rightRect.left - navbarRect.left - 12
      const available = Math.max(0, right - left)
      this.navSearchStyle = {
        '--nav-search-left': `${left}px`,
        '--nav-search-max-width': `${available}px`
      }
    },
    handleNavKeywordInput() {
      this.activeMenuIndex = 0
      this.menuNavigated = false
      this.showMenuSuggestions = Boolean(this.navKeyword.trim())
    },
    handleNavSearchFocus() {
      if (this.navKeyword.trim()) this.showMenuSuggestions = true
    },
    handleNavClickOutside(event) {
      const searchArea = this.$refs.navSearchArea
      if (searchArea && !searchArea.contains(event.target)) this.closeMenuSuggestions()
    },
    closeMenuSuggestions() {
      this.showMenuSuggestions = false
      this.activeMenuIndex = 0
      this.menuNavigated = false
    },
    selectMenuOption(index) {
      this.activeMenuIndex = index
    },
    menuTextParts(text) {
      const source = String(text || '')
      const keyword = this.navKeyword.trim().toLowerCase()
      if (!keyword) return [{ text: source, matched: false }]
      const lower = source.toLowerCase()
      const direct = lower.indexOf(keyword)
      if (direct >= 0) {
        return [
          { text: source.slice(0, direct), matched: false },
          { text: source.slice(direct, direct + keyword.length), matched: true },
          { text: source.slice(direct + keyword.length), matched: false }
        ].filter(part => part.text)
      }
      if (!isSubsequence(keyword, lower)) return [{ text: source, matched: false }]
      let index = 0
      return Array.from(source).map(char => {
        const matched = index < keyword.length && char.toLowerCase() === keyword[index]
        if (matched) index += 1
        return { text: char, matched }
      })
    },
    moveMenuActive(step) {
      if (!this.navKeyword.trim() || !this.menuSuggestions.length) return
      this.showMenuSuggestions = true
      this.menuNavigated = true
      const count = this.menuSuggestions.length
      this.activeMenuIndex = (this.activeMenuIndex + step + count) % count
      this.$nextTick(() => {
        const active = document.getElementById(`nav-menu-option-${this.activeMenuIndex}`)
        if (active) active.scrollIntoView({ block: 'nearest' })
      })
    },
    handleNavEnter() {
      if (this.showMenuSuggestions && this.menuNavigated && this.menuSuggestions[this.activeMenuIndex]) {
        this.openMenuSuggestion(this.menuSuggestions[this.activeMenuIndex])
        return
      }
      this.navSearch()
    },
    openMenuSuggestion(item) {
      this.closeMenuSuggestions()
      if (isExternal(item.path)) {
        window.open(item.path, '_blank', 'noopener')
        return
      }
      this.$router.push({ path: item.path, query: item.query }).catch(() => {})
    },
    toggleFullSearchAi() {
      const next = !this.fullSearchAiExpand
      this.closeMenuSuggestions()
      this.fullSearchAiExpand = next
      this.$root.$emit('full-search-ai-toggle-requested', next)
      clearTimeout(this._navAiCloseTipTimer)
      this.navAiCloseTipVisible = !next
      if (!next) {
        this._navAiCloseTipTimer = setTimeout(() => { this.navAiCloseTipVisible = false }, 5000)
      }
    },
    syncFullSearchState(state) {
      if (!state) return
      this.navKeyword = state.keyword || ''
      this.fullSearchAiExpand = Boolean(state.aiExpand)
    },
    navSearch() {
      this.closeMenuSuggestions()
      const keyword = (this.navKeyword || '').trim()
      const params = { method: '1' }
      if (keyword) params.keyword = keyword
      this.$router.push({
        name: 'fullSearch',
        query: { num: Math.random() + '' },
        params
      })
    }
  }
}
</script>

<style lang="scss">
.navbar .right-menu .avatar-wrapper .nav-search-center {
  position: absolute;
  top: 16px;
  left: var(--nav-search-left, 30%);
  z-index: 2000;
  width: var(--nav-search-max-width, 40%);
  pointer-events: none;

  .avatar-wrapper-search {
    position: relative;
    display: flex;
    align-items: center;
    width: min(420px, 100%);
    height: 44px;
    margin: 0 auto;
    padding: 0 5px 0 16px;
    border-radius: 22px;
    background: rgba(255, 255, 255, .92);
    box-shadow: 0 0 0 1px rgba(220, 250, 255, .65), 0 0 18px rgba(76, 216, 255, .45);
    cursor: text;
    container-type: inline-size;
    pointer-events: auto;
    transition: width .22s ease, background .2s ease;

    .nav-search-fill { border-radius: 22px; }
  }

  &:hover .avatar-wrapper-search,
  &:focus-within .avatar-wrapper-search {
    width: min(600px, 100%);
  }

  .nav-search-prefix,
  .avatar-wrapper-icon,
  .avatar-wrapper-content,
  .nav-ai-toggle {
    position: relative;
    z-index: 2;
  }

  .nav-search-prefix {
    flex: 0 0 auto;
    margin-right: 10px;
    color: #7b8ba0;
    font-size: 16px;
  }

  .avatar-wrapper-content {
    flex: 1 1 auto;
    min-width: 0;
    height: 100%;
    margin-right: 8px;
    border: none;
    outline: none;
    background: none;
    color: #1f2329;
    font-size: 13px;

    &::placeholder { color: #8793a1; }
  }

  .avatar-wrapper-icon {
    flex: 0 0 auto;
    padding: 7px;
    color: #0171b2;
    font-size: 19px;
    cursor: pointer;
  }

  .nav-ai-toggle {
    display: inline-flex;
    flex: 0 0 auto;
    align-items: center;
    gap: 5px;
    height: 28px;
    padding: 0 9px;
    margin-right: 4px;
    border: 1px solid #e0e3e9;
    border-radius: 14px;
    background: #fff;
    color: #5f6368;
    font-size: 12px;
    white-space: nowrap;
    cursor: pointer;

    .ai-dot {
      width: 6px;
      height: 6px;
      border-radius: 50%;
      background: #9aa0a6;
    }

    &.active {
      border-color: transparent;
      background: linear-gradient(120deg, #5856d6, #af52de, #ff3b30, #ff9500, #5856d6);
      background-size: 300% 100%;
      color: #fff;
      animation: navAiPillFlow 4s linear infinite;

      .ai-dot { background: #fff; }
    }
  }

  .nav-search-ring,
  .nav-search-glow,
  .nav-search-fill {
    position: absolute;
    border-radius: 22px;
    pointer-events: none;
  }

  .nav-search-ring {
    inset: -2.5px;
    z-index: 0;
    background: conic-gradient(from var(--navang), #7df9ff, #4cd8ff, #6aa9ff, #7df9ff);
    animation: navRingSpin 6s linear infinite;
  }

  .nav-search-glow {
    inset: -7px;
    z-index: 0;
    background: conic-gradient(from var(--navang), #7df9ff, #4cd8ff, #6aa9ff, #7df9ff);
    filter: blur(9px);
    opacity: .6;
  }

  .nav-search-fill {
    inset: 0;
    z-index: 1;
    background: rgba(255, 255, 255, .94);
  }

  .avatar-wrapper-search.ai-enabled {
    .nav-search-ring,
    .nav-search-glow {
      background: conic-gradient(from var(--navang), #ff3b30, #ff9500, #ffcc00, #34c759, #00c7be, #30b0ff, #5856d6, #af52de, #ff3b30);
      animation: navRingSpin 4s linear infinite;
    }
  }

  .nav-menu-suggestions {
    width: min(420px, 100%);
    margin: 9px auto 0;
    overflow: hidden;
    border: 1px solid rgba(220, 230, 240, .95);
    border-radius: 16px;
    background: rgba(255, 255, 255, .98);
    box-shadow: 0 14px 42px rgba(36, 64, 96, .18);
    pointer-events: auto;
  }

  &:hover .nav-menu-suggestions,
  &:focus-within .nav-menu-suggestions {
    width: min(600px, 100%);
  }

  .nav-menu-suggestions-title {
    display: flex;
    justify-content: space-between;
    padding: 13px 16px 9px;
    color: #7b8ba0;
    font-size: 12px;
  }

  .nav-menu-header-meta {
    display: flex;
    align-items: center;
    gap: 10px;
  }

  .nav-menu-keyboard-hint {
    color: #9aa4b2;
    font-size: 11px;
    white-space: nowrap;
  }

  .nav-menu-count {
    min-width: 20px;
    padding: 0 6px;
    border-radius: 10px;
    background: #edf6fb;
    color: #0171b2;
    text-align: center;
  }

  .nav-menu-options {
    max-height: clamp(220px, calc(100vh - 220px), 480px);
    padding: 0 7px 6px;
    overflow-y: auto;
    scrollbar-width: thin;
    scrollbar-color: #c4d5e2 transparent;

    &::-webkit-scrollbar {
      width: 6px;
    }

    &::-webkit-scrollbar-thumb {
      background: #c4d5e2;
      border-radius: 6px;
    }
  }

  .nav-menu-option {
    display: flex;
    align-items: center;
    gap: 10px;
    width: 100%;
    padding: 9px 10px;
    border: none;
    border-radius: 10px;
    background: transparent;
    text-align: left;
    cursor: pointer;

    &:hover,
    &.is-active { background: #edf6fb; }
  }

  .nav-menu-option-icon {
    display: inline-flex;
    flex: 0 0 30px;
    align-items: center;
    justify-content: center;
    width: 30px;
    height: 30px;
    border-radius: 9px;
    background: #f0f5f9;
    color: #0171b2;
  }

  .nav-menu-option-text {
    display: flex;
    flex: 1;
    min-width: 0;
    flex-direction: column;
    gap: 3px;
  }

  .nav-menu-option-title {
    overflow: hidden;
    color: #1f2329;
    font-size: 13px;
    text-overflow: ellipsis;
    white-space: nowrap;

    .is-match {
      color: #0171b2;
      font-weight: 600;
    }
  }

  .nav-menu-option-path {
    overflow: hidden;
    color: #9aa0a6;
    font-size: 11px;
    text-overflow: ellipsis;
    white-space: nowrap;

    .is-match {
      color: #2d86b5;
      font-weight: 500;
    }
  }

  .nav-menu-option-arrow { color: #b0b8c3; }

  .nav-menu-empty {
    padding: 20px 16px;
    color: #9aa0a6;
    font-size: 12px;
    text-align: center;
  }

  .nav-menu-result-note {
    padding: 7px 16px;
    border-top: 1px solid #eef1f4;
    background: #fafcfd;
    color: #8a94a3;
    font-size: 11px;
    line-height: 16px;
    text-align: center;
  }

  .nav-menu-fullsearch {
    display: flex;
    align-items: center;
    gap: 7px;
    width: 100%;
    padding: 12px 16px;
    border: none;
    border-top: 1px solid #eef1f4;
    background: #fafcfd;
    color: #0171b2;
    font-size: 12px;
    cursor: pointer;
  }

  .nav-ai-close-tip {
    position: absolute;
    top: calc(100% + 8px);
    right: 0;
    z-index: 20;
    display: flex;
    align-items: center;
    gap: 6px;
    max-width: calc(100vw - 24px);
    padding: 8px 12px;
    border: 1px solid #e6f3fa;
    border-radius: 12px;
    background: #fff;
    box-shadow: 0 6px 20px rgba(1, 113, 178, .14);
    color: #5f6368;
    font-size: 12px;
    line-height: 18px;
    white-space: nowrap;
    pointer-events: none;
    animation: navAiTipIn .16s ease-out;

    .el-icon-info { color: #0171b2; }

    &::before {
      content: '';
      position: absolute;
      top: -5px;
      right: 24px;
      width: 9px;
      height: 9px;
      border-top: 1px solid #e6f3fa;
      border-left: 1px solid #e6f3fa;
      background: #fff;
      transform: rotate(45deg);
    }
  }
}

@media screen and (max-width: 1300px) {
  .navbar .nav-menu-keyboard-hint {
    display: none;
  }
}

@container (max-width: 320px) {
  .navbar .right-menu .avatar-wrapper .nav-search-center .avatar-wrapper-search .nav-search-prefix,
  .navbar .right-menu .avatar-wrapper .nav-search-center .avatar-wrapper-search .nav-ai-toggle {
    display: none;
  }

  .navbar .right-menu .avatar-wrapper .nav-search-center .avatar-wrapper-search .avatar-wrapper-content::placeholder {
    color: transparent;
  }
}

@property --navang {
  syntax: '<angle>';
  initial-value: 0deg;
  inherits: false;
}

@keyframes navRingSpin { to { --navang: 360deg; } }
@keyframes navAiPillFlow { to { background-position: 300% 0; } }
@keyframes navAiTipIn {
  from { opacity: 0; transform: translateY(-4px); }
  to { opacity: 1; transform: translateY(0); }
}

@media (prefers-reduced-motion: reduce) {
  .navbar .nav-search-ring,
  .navbar .nav-search-glow,
  .navbar .nav-ai-toggle {
    animation: none;
  }

  .navbar .nav-search-center,
  .navbar .nav-search-center .avatar-wrapper-search,
  .navbar .nav-search-center .nav-menu-suggestions {
    transition: none;
  }
}
</style>
