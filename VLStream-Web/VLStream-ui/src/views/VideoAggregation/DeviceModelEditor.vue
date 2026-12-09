<template>
  <div v-loading="loading" class="pro-page">
    <div class="pro-surface">
      <!-- Top Breadcrumb + Version + Publish Bar -->
      <div class="dme-topbar">
        <div class="pro-section-title">
          <el-button link class="crumb-link" @click="router.push('/device-models')">
            {{ $tp('设备模型') }}
          </el-button>
          <span class="crumb-sep">/</span>
          <span>{{ $tp('编辑模型') }}</span>
          <span v-if="product.name" class="crumb-model-name">· {{ product.name }}</span>
          <span class="pro-status-pill" :class="product.publishedVersion > 0 ? 'is-green' : 'is-gray'">
            {{ product.publishedVersion > 0 ? `v${product.publishedVersion} ${$tp('已发布')}` : $tp('草稿') }}
          </span>
        </div>
        <div class="pro-toolbar-right">
          <el-button class="pro-btn-soft" @click="saveAllDraft">{{ $tp('保存草稿') }}</el-button>
          <el-button class="pro-btn-primary" @click="handlePublish">{{ $tp('发布版本') }}</el-button>
        </div>
      </div>

      <!-- 5 MasterGo Top Underline Tabs -->
      <div class="pro-underline-tabs">
        <button
          v-for="tab in editorTabs"
          :key="tab.key"
          type="button"
          class="pro-underline-tab"
          :class="{ 'is-active': activeTab === tab.key }"
          @click="activeTab = tab.key"
        >
          {{ $tp(tab.label) }}
        </button>
      </div>

      <!-- TAB 1: 元件详情 -->
      <div v-show="activeTab === 'info'" class="tab-panel">
        <el-form label-width="110px" class="info-form">
          <el-form-item :label="$tp('介绍图')">
            <div class="field-block">
              <div class="pro-upload-grid">
                <div
                  v-for="(img, idx) in coverImages"
                  :key="`cover-${idx}`"
                  class="pro-upload-tile"
                >
                  <img :src="img" alt="cover" />
                  <button
                    type="button"
                    class="pro-upload-remove"
                    :title="$tp('删除')"
                    @click.stop="removeCoverImage(idx)"
                  >
                    ×
                  </button>
                </div>
                <div
                  v-for="slotIdx in emptyCoverSlots"
                  :key="`slot-${slotIdx}`"
                  class="pro-upload-tile"
                  @click="triggerCoverUpload"
                >
                  <el-icon :size="22" color="#94a3b8"><Plus /></el-icon>
                </div>
              </div>
              <input
                ref="coverInputRef"
                type="file"
                accept="image/jpeg,image/png"
                style="display: none"
                @change="onCoverFileSelected"
              />
              <div class="hint-caption">
                {{ $tp('支持 JPG / JPEG / PNG 格式，建议尺寸 800x600，大小不超过 5MB') }}
              </div>
            </div>
          </el-form-item>

          <el-form-item :label="$tp('元件名称')" required>
            <el-input
              v-model="product.name"
              :placeholder="$tp('请输入模型名称')"
              style="max-width: 460px"
            />
          </el-form-item>

          <el-form-item :label="$tp('模型规格')">
            <div class="meta-row">
              <el-input
                v-model="product.vendor"
                :placeholder="$tp('厂商')"
                style="width: 180px"
              />
              <el-select v-model="product.nodeType" :placeholder="$tp('节点类型')" style="width: 150px">
                <el-option :label="$tp('直连设备')" value="DIRECT" />
                <el-option :label="$tp('网关设备')" value="GATEWAY" />
                <el-option :label="$tp('子设备')" value="SUB_DEVICE" />
              </el-select>
              <el-select v-model="product.protocolType" :placeholder="$tp('接入协议')" style="width: 170px">
                <el-option
                  v-for="opt in PROTOCOL_OPTIONS"
                  :key="opt.value"
                  :label="$tp(opt.label)"
                  :value="opt.value"
                />
              </el-select>
            </div>
          </el-form-item>

          <el-form-item :label="$tp('设备图标')">
            <div class="field-block">
              <div class="icon-upload-row">
                <div class="pro-upload-tile" @click="triggerIconUpload">
                  <img v-if="isImageUrl(product.iconUrl)" :src="product.iconUrl" alt="icon" />
                  <el-icon v-else-if="product.iconUrl" :size="28" color="#2468f2">
                    <component :is="resolveIconComp(product.iconUrl)" />
                  </el-icon>
                  <el-icon v-else :size="22" color="#94a3b8"><Plus /></el-icon>
                  <button
                    v-if="product.iconUrl"
                    type="button"
                    class="pro-upload-remove"
                    :title="$tp('删除')"
                    @click.stop="product.iconUrl = ''"
                  >
                    ×
                  </button>
                </div>
                <el-button class="pro-btn-soft" @click="iconLibraryDialog.visible = true">
                  <el-icon><Grid /></el-icon>
                  <span>{{ $tp('从图标库选择') }}</span>
                </el-button>
                <input
                  ref="iconInputRef"
                  type="file"
                  accept="image/jpeg,image/png"
                  style="display: none"
                  @change="onIconFileSelected"
                />
              </div>
              <div class="hint-caption">{{ $tp('建议上传48*48尺寸大小的png、jpg图片') }}</div>
            </div>
          </el-form-item>

          <el-form-item :label="$tp('简介')">
            <div class="pro-ai-field-wrap" style="max-width: 760px">
              <div class="pro-ai-field-main">
                <el-input
                  v-model="product.description"
                  type="textarea"
                  :rows="4"
                  maxlength="500"
                  show-word-limit
                  :placeholder="$tp('请输入简介')"
                />
              </div>
              <button
                type="button"
                class="pro-ai-btn"
                :disabled="aiGeneratingSummary"
                :title="$tp('点击使用 OortCloud AI 一键生成描述')"
                @click="handleGenerateDetailSummary"
              >
                <el-icon v-if="aiGeneratingSummary" class="is-loading"><Loading /></el-icon>
                <oort-svg-icon v-else width="14" height="14" name="ai" />
                <span>{{ aiGeneratingSummary ? $tp('生成中') : 'AI' }}</span>
              </button>
            </div>
          </el-form-item>

          <el-form-item :label="$tp('详细介绍')">
            <div class="pro-rich-editor" style="width: 100%; max-width: 960px">
              <div class="pro-rich-toolbar">
                <button type="button" class="pro-rich-tool-btn" @click="appendDetailSnippet('**加粗重点**')">B</button>
                <button type="button" class="pro-rich-tool-btn" @click="appendDetailSnippet('*斜体说明*')">I</button>
                <button type="button" class="pro-rich-tool-btn" @click="appendDetailSnippet('\n## 接入说明\n')">H2</button>
                <button type="button" class="pro-rich-tool-btn" @click="appendDetailSnippet('\n- 支持 VLStream MQTT 协议上报与远程控制\n')">• List</button>
                <button type="button" class="pro-rich-tool-btn" @click="appendDetailSnippet('\n`温度 / 湿度 / 设备状态`\n')">&lt;/&gt;</button>
              </div>
              <el-input
                v-model="product.detailHtml"
                type="textarea"
                :rows="7"
                :placeholder="$tp('请输入详细介绍或接入说明')"
              />
            </div>
          </el-form-item>
        </el-form>

        <div class="info-footer">
          <el-button class="pro-btn-cancel" @click="router.push('/device-models')">{{ $tp('取消') }}</el-button>
          <el-button class="pro-btn-confirm" @click="saveProductInfo">{{ $tp('确定') }}</el-button>
        </div>
      </div>

      <!-- TAB 2: 创建主表 (Schema 驱动物模型 TSL + 视图卡片) -->
      <div v-show="activeTab === 'tsl'" class="tab-panel">
        <div class="trait-bar">
          <span class="trait-label">{{ $tp('预置能力') }}：</span>
          <el-checkbox-group v-model="selectedTraits" @change="onTraitsChanged">
            <el-checkbox v-for="t in allTraits" :key="t.traitCode" :value="t.traitCode">
              {{ t.name }}
            </el-checkbox>
          </el-checkbox-group>
        </div>

        <div class="pro-section-title" style="margin-bottom: 12px">{{ $tp('主表') }}</div>

        <div class="pro-toolbar">
          <div class="pro-toolbar-left">
            <el-button class="pro-btn-primary" @click="openPropDialog()">
              <el-icon><Plus /></el-icon>
              <span>{{ $tp('新增属性') }}</span>
            </el-button>
            <div class="pro-pill-group">
              <button type="button" class="pro-pill-item" @click="openEventDialog()">
                {{ $tp('新增事件') }}
              </button>
              <span class="pro-pill-divider" />
              <button type="button" class="pro-pill-item" @click="saveAllDraft">
                {{ $tp('保存草稿') }}
              </button>
              <span class="pro-pill-divider" />
              <button
                type="button"
                class="pro-pill-item"
                :disabled="!selectedPropRows.length"
                @click="deleteSelectedProps"
              >
                {{ $tp('删除') }}
              </button>
            </div>
          </div>
          <div class="pro-toolbar-right">
            <el-input
              v-model="propKeyword"
              class="pro-search-pill"
              clearable
              :placeholder="$tp('搜索属性名称 / 标识符')"
            >
              <template #prefix><el-icon><Search /></el-icon></template>
            </el-input>
            <el-button class="pro-icon-btn" :title="$tp('刷新')" @click="loadAll">
              <el-icon><RefreshRight /></el-icon>
            </el-button>
          </div>
        </div>

        <el-table
          :data="filteredProperties"
          class="pro-table"
          @selection-change="onPropSelectionChange"
        >
          <el-table-column type="selection" width="46" />
          <el-table-column type="index" :label="$tp('序号')" width="68" />
          <el-table-column prop="identifier" :label="$tp('标识符')" min-width="150" />
          <el-table-column prop="name" :label="$tp('属性名称')" min-width="160" />
          <el-table-column prop="dataType" :label="$tp('数据类型')" width="130">
            <template #default="{ row }">
              <span class="pro-status-pill is-blue" :title="row.dataType">{{ $tp(formatDataType(row.dataType)) }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="accessMode" :label="$tp('读写权限')" width="110">
            <template #default="{ row }">
              <span class="pro-status-pill" :class="row.accessMode === 'rw' ? 'is-green' : 'is-gray'">
                {{ $tp(formatAccessMode(row.accessMode)) }}
              </span>
            </template>
          </el-table-column>
          <el-table-column :label="$tp('取值范围 / 单位')" min-width="160">
            <template #default="{ row }">
              {{ row.specs?.min ?? '-' }} ~ {{ row.specs?.max ?? '-' }} {{ row.specs?.unit || '' }}
            </template>
          </el-table-column>
          <el-table-column :label="$tp('操作')" width="140" align="right">
            <template #default="{ row, $index }">
              <div class="pro-row-actions">
                <el-button link type="primary" @click="openPropDialog(row, findPropIndex(row))">
                  <el-icon><EditPen /></el-icon>
                </el-button>
                <el-button link type="danger" @click="tsl.properties.splice(findPropIndex(row, $index), 1)">
                  <el-icon><Delete /></el-icon>
                </el-button>
              </div>
            </template>
          </el-table-column>
        </el-table>

        <div class="pro-toolbar" style="margin-top: 22px">
          <div class="pro-section-title">{{ $tp('事件定义') }}</div>
          <el-button class="pro-btn-soft" size="small" @click="openEventDialog">
            <el-icon><Plus /></el-icon>
            <span>{{ $tp('新增事件') }}</span>
          </el-button>
        </div>

        <el-table :data="tsl.events" class="pro-table">
          <el-table-column type="index" :label="$tp('序号')" width="68" />
          <el-table-column prop="identifier" :label="$tp('标识符')" min-width="180" />
          <el-table-column prop="name" :label="$tp('事件名称')" min-width="200" />
          <el-table-column prop="level" :label="$tp('事件级别')" width="140">
            <template #default="{ row }">
              <span class="pro-status-pill" :class="row.level === 'error' ? 'is-red' : (row.level === 'alert' ? 'is-amber' : 'is-blue')">
                {{ row.level }}
              </span>
            </template>
          </el-table-column>
          <el-table-column :label="$tp('操作')" width="100" align="right">
            <template #default="{ $index }">
              <el-button link type="danger" @click="tsl.events.splice($index, 1)">
                <el-icon><Delete /></el-icon>
              </el-button>
            </template>
          </el-table-column>
        </el-table>

        <!-- MasterGo 界面 Section (Schema-Driven Views) -->
        <div class="pro-section-title" style="margin-top: 26px; margin-bottom: 12px">{{ $tp('界面') }}</div>
        <div class="views-subtitle">{{ $tp('默认界面') }}</div>
        <div class="pro-view-cards">
          <div v-for="card in defaultSchemaViews" :key="card.key" class="pro-view-card is-default">
            <div class="view-card-top">
              <div>
                <div class="view-card-title">{{ $tp(card.title) }}</div>
                <div class="view-card-sub">{{ $tp(card.sub) }}</div>
              </div>
              <el-dropdown trigger="click" @command="cmd => handleViewCardAction(cmd, card)">
                <el-button link style="color: #ffffff; padding: 0">•••</el-button>
                <template #dropdown>
                  <el-dropdown-menu>
                    <el-dropdown-item command="preview">{{ $tp('预览设备详情') }}</el-dropdown-item>
                    <el-dropdown-item command="json">{{ $tp('查看模型配置') }}</el-dropdown-item>
                  </el-dropdown-menu>
                </template>
              </el-dropdown>
            </div>
            <div class="view-card-foot">
              <span>{{ product.createBy || 'system' }}</span>
              <span>{{ formatShortDate(product.updateTime || product.createTime) }}</span>
            </div>
          </div>
        </div>

        <div class="views-subtitle" style="margin-top: 16px">{{ $tp('全部界面') }}</div>
        <div class="pro-view-cards">
          <div
            v-for="card in secondarySchemaViews"
            :key="card.key"
            class="pro-view-card is-secondary"
            @click="handleSecondaryViewClick(card)"
          >
            <div>
              <div class="view-card-title">{{ $tp(card.title) }}</div>
              <div class="view-card-sub muted">{{ $tp(card.sub) }}</div>
            </div>
            <div class="view-card-foot muted">
              <span>{{ product.productKey }}</span>
              <span>{{ $tp('版本') }} v{{ product.publishedVersion || 1 }}</span>
            </div>
          </div>
        </div>
      </div>

      <!-- TAB 3: 创建状态表 (数字影子) -->
      <div v-show="activeTab === 'shadow'" class="tab-panel">
        <div class="notice-banner">
          {{ $tp('状态表根据主表属性自动生成，自动记录设备最新上报值与平台下发期望值，无需手动建表。') }}
        </div>
        <div class="shadow-grid">
          <div>
            <div class="pro-section-title" style="margin-bottom: 12px">{{ $tp('状态字段映射') }}</div>
            <el-table :data="tsl.properties" class="pro-table">
              <el-table-column prop="identifier" :label="$tp('属性标识')" min-width="140" />
              <el-table-column prop="name" :label="$tp('名称')" min-width="140" />
              <el-table-column :label="$tp('状态同步方式')" min-width="170">
                <template #default="{ row }">
                  <span class="pro-status-pill" :class="row.accessMode === 'rw' ? 'is-green' : 'is-blue'">
                    {{ row.accessMode === 'rw' ? $tp('上报 + 远程可改') : $tp('仅设备上报') }}
                  </span>
                </template>
              </el-table-column>
            </el-table>
          </div>
          <div>
            <div class="pro-toolbar">
              <div class="pro-section-title">{{ $tp('状态数据结构预览') }}</div>
              <el-button class="pro-btn-soft" size="small" @click="copyText(shadowSchemaPreview)">
                {{ $tp('复制 JSON') }}
              </el-button>
            </div>
            <pre class="pro-dark-terminal" style="min-height: 280px">{{ shadowSchemaPreview }}</pre>
          </div>
        </div>
      </div>

      <!-- TAB 4: 控制面板 -->
      <div v-show="activeTab === 'control'" class="tab-panel">
        <div class="pro-toolbar">
          <div class="pro-section-title">{{ $tp('控制指令定义') }}</div>
          <el-button class="pro-btn-primary" @click="openServiceDialog">
            <el-icon><Plus /></el-icon>
            <span>{{ $tp('新增指令') }}</span>
          </el-button>
        </div>

        <el-table :data="tsl.services" class="pro-table">
          <el-table-column prop="identifier" :label="$tp('指令标识')" min-width="180" />
          <el-table-column prop="name" :label="$tp('指令名称')" min-width="200" />
          <el-table-column prop="callType" :label="$tp('调用方式')" width="130">
            <template #default="{ row }">
              <span class="pro-status-pill is-blue">{{ $tp(formatCallType(row.callType)) }}</span>
            </template>
          </el-table-column>
          <el-table-column :label="$tp('输入参数')" min-width="180">
            <template #default="{ row }">
              {{ row.inputParams?.length ? row.inputParams.map(p => p.name || p.identifier).join(', ') : $tp('无参数') }}
            </template>
          </el-table-column>
          <el-table-column :label="$tp('操作')" width="100" align="right">
            <template #default="{ $index }">
              <el-button link type="danger" @click="tsl.services.splice($index, 1)">
                <el-icon><Delete /></el-icon>
              </el-button>
            </template>
          </el-table-column>
        </el-table>

        <div class="pro-section-title" style="margin: 22px 0 12px">{{ $tp('自动生成控制卡片预览') }}</div>
        <div class="preview-cards">
          <div v-for="svc in tsl.services" :key="svc.identifier" class="preview-card">
            <div class="pc-head">
              <strong>{{ svc.name }}</strong>
              <span class="pro-status-pill is-blue">{{ $tp('远程控制') }}</span>
            </div>
            <div class="pc-sub">{{ svc.identifier }}</div>
            <el-button class="pro-btn-soft" size="small" style="align-self: flex-end">{{ $tp('下发指令') }}</el-button>
          </div>
          <div
            v-for="rwProp in writableProperties"
            :key="`rw-${rwProp.identifier}`"
            class="preview-card"
          >
            <div class="pc-head">
              <strong>{{ rwProp.name }}</strong>
              <span class="pro-status-pill is-green">{{ $tp('参数设置') }}</span>
            </div>
            <div class="pc-sub">{{ rwProp.identifier }} ({{ $tp(formatDataType(rwProp.dataType)) }})</div>
            <el-button class="pro-btn-soft" size="small" style="align-self: flex-end">{{ $tp('期望值设置') }}</el-button>
          </div>
        </div>
      </div>

      <!-- TAB 5: 业务 (主设备/子设备 + 记录/文件/音视频 + From/To/Feed/doc) -->
      <div v-show="activeTab === 'biz'" class="tab-panel">
        <!-- Top Device Selector Chips -->
        <div class="pro-device-chips">
          <button
            type="button"
            class="pro-device-chip"
            :class="{ 'is-active': activeBizDeviceId === '' }"
            @click="selectBizDevice('')"
          >
            {{ $tp('主设备') }}
          </button>
          <button
            v-for="dev in productDevices"
            :key="dev.deviceId"
            type="button"
            class="pro-device-chip"
            :class="{ 'is-active': activeBizDeviceId === dev.deviceId }"
            @click="selectBizDevice(dev.deviceId)"
          >
            {{ dev.deviceName }} ({{ dev.deviceId }})
          </button>
        </div>

        <!-- Business Channel Underline Tabs -->
        <div class="pro-underline-tabs">
          <button
            v-for="ch in bizChannelOptions"
            :key="ch.key"
            type="button"
            class="pro-underline-tab"
            :class="{ 'is-active': bizChannel === ch.key }"
            @click="switchBizChannel(ch.key)"
          >
            {{ $tp(ch.label) }}
          </button>
        </div>

        <!-- Stage Pill Selector -->
        <div class="pro-stage-pills">
          <button
            v-for="stg in currentStageOptions"
            :key="stg.key"
            type="button"
            class="pro-stage-pill"
            :class="{ 'is-active': activeStageModel === stg.key }"
            @click="selectStage(stg.key)"
          >
            {{ stg.label }}
          </button>
        </div>

        <div class="biz-split">
          <!-- Decoupled Left Protocol Tree -->
          <div class="pro-proto-tree">
            <div v-for="grp in activeProtocolGroups" :key="grp.groupName" class="proto-group">
              <div class="pro-proto-group-title">
                <el-icon color="#2468f2"><FolderOpened /></el-icon>
                <span>{{ $tp(grp.groupName) }}</span>
              </div>
              <div
                v-for="item in grp.items"
                :key="item.key"
                class="pro-proto-item"
                :class="{ 'is-active': selectedProtocol === item.key }"
                @click="selectedProtocol = item.key"
              >
                <el-icon><Document /></el-icon>
                <span>{{ $tp(item.label) }}</span>
              </div>
            </div>
          </div>

          <!-- Right Panel Content -->
          <div class="biz-content">
            <!-- RECORD CHANNEL -->
            <template v-if="bizChannel === 'record'">
              <!-- record -> From -->
              <template v-if="recordStage === 'from'">
                <div class="pro-underline-tabs" style="margin-bottom: 14px">
                  <button
                    type="button"
                    class="pro-underline-tab"
                    :class="{ 'is-active': recordFromSubTab === 'codec' }"
                    @click="recordFromSubTab = 'codec'"
                  >
                    {{ $tp('解释器') }}
                  </button>
                  <button
                    type="button"
                    class="pro-underline-tab"
                    :class="{ 'is-active': recordFromSubTab === 'tags' }"
                    @click="recordFromSubTab = 'tags'"
                  >
                    {{ $tp('协议标签') }}
                  </button>
                </div>

                <!-- 解释器 List -->
                <div v-if="recordFromSubTab === 'codec'">
                  <div class="codec-add-tile" @click="openCodecDialog">
                    <el-icon :size="18" color="#64748b"><Plus /></el-icon>
                    <span>{{ $tp('新建解释器') }}</span>
                    <span class="hint-caption" style="margin-left: 8px">
                      ({{ $tp('支持字段映射与安全脚本解析（不支持原生二进制插件）') }})
                    </span>
                  </div>

                  <div
                    v-for="(codec, idx) in codecs"
                    :key="codec.id"
                    class="pro-codec-row"
                    :class="{ 'is-active': idx === 0 }"
                  >
                    <div class="codec-main">
                      <strong>{{ codec.name }}</strong>
                      <span class="pro-status-pill is-blue">{{ $tp(formatCodecType(codec.codecType)) }}</span>
                      <span class="pro-sub-text">{{ $tp(formatCodecDirection(codec.direction)) }} · {{ codec.scriptContent }}</span>
                    </div>
                    <div class="codec-actions">
                      <span v-if="idx === 0" class="codec-active-badge">
                        {{ $tp('当前生效') }} <el-icon><CircleCheckFilled /></el-icon>
                      </span>
                      <el-button link type="danger" @click="removeCodec(codec.id)">
                        <el-icon><Delete /></el-icon>
                      </el-button>
                    </div>
                  </div>
                </div>

                <!-- 协议标签 Builder Preview (Phase 3 Spec) -->
                <div v-else>
                  <div class="pro-toolbar">
                    <div class="pro-section-title">{{ $tp('编辑协议标签') }}</div>
                    <el-button class="pro-btn-soft" size="small" @click="tagSpecDialogVisible = true">
                      ? {{ $tp('协议标签规则') }}
                    </el-button>
                  </div>
                  <div class="tag-preview-box">
                    <span class="tag-preview-label">{{ $tp('当前协议标签序列') }}：</span>
                    <code>{{ selectedProtoTags.join(' ') || '[H:#AA] [S:,] [D?] [TE:0D0A]' }}</code>
                  </div>
                  <div class="tag-palette">
                    <div class="tag-row">
                      <span class="tag-row-title">{{ $tp('数据头标签') }}</span>
                      <button type="button" class="pro-tag-chip is-head" @click="appendProtoTag('[H:#AA]')">[H:数据]</button>
                      <button type="button" class="pro-tag-chip is-head" @click="appendProtoTag('[HE:5500]')">[HE:数据]</button>
                    </div>
                    <div class="tag-row">
                      <span class="tag-row-title">{{ $tp('分隔符标签') }}</span>
                      <button type="button" class="pro-tag-chip" @click="appendProtoTag('[S:,]')">[S:数据]</button>
                      <button type="button" class="pro-tag-chip" @click="appendProtoTag('[SE:2C]')">[SE:数据]</button>
                      <button type="button" class="pro-tag-chip" @click="appendProtoTag('[SN[4]]')">[SN[长度]]</button>
                    </div>
                    <div class="tag-row">
                      <span class="tag-row-title">{{ $tp('数据标签') }}</span>
                      <button type="button" class="pro-tag-chip" @click="appendProtoTag('[D?]')">[D?]</button>
                      <button type="button" class="pro-tag-chip" @click="appendProtoTag('[STR?]')">[STR?]</button>
                      <button type="button" class="pro-tag-chip" @click="appendProtoTag('[D[4]]')">[D[长度]]</button>
                      <button type="button" class="pro-tag-chip" @click="appendProtoTag('[GPS]')">[GPS]</button>
                    </div>
                    <div class="tag-row">
                      <span class="tag-row-title">{{ $tp('结束符标签') }}</span>
                      <button type="button" class="pro-tag-chip is-tail" @click="appendProtoTag('[TE:0D0A]')">[TE:数据]</button>
                      <button type="button" class="pro-tag-chip is-tail" @click="appendProtoTag('[CRC16]')">[CRC16]</button>
                      <button type="button" class="pro-tag-chip is-tail" @click="appendProtoTag('[CRC8]')">[CRC8]</button>
                      <el-button link type="primary" size="small" @click="selectedProtoTags = []">{{ $tp('清空标签') }}</el-button>
                    </div>
                  </div>
                </div>
              </template>

              <!-- record -> To -->
              <template v-else-if="recordStage === 'to'">
                <div class="pro-underline-tabs" style="margin-bottom: 14px">
                  <button
                    v-for="sub in recordToTabs"
                    :key="sub.key"
                    type="button"
                    class="pro-underline-tab"
                    :class="{ 'is-active': toSubTab === sub.key }"
                    @click="toSubTab = sub.key"
                  >
                    {{ $tp(sub.label) }}
                  </button>
                </div>

                <!-- Triggers -->
                <template v-if="toSubTab === 'triggers'">
                  <div class="pro-toolbar">
                    <div class="pro-toolbar-left">
                      <el-button class="pro-btn-primary" @click="openTriggerDialog(false)">
                        <el-icon><Plus /></el-icon>
                        <span>{{ $tp('添加触发器') }}</span>
                      </el-button>
                      <div class="pro-pill-group">
                        <button type="button" class="pro-pill-item" @click="openAlarmLogsDrawer">
                          {{ $tp('报警记录') }}
                        </button>
                        <span class="pro-pill-divider" />
                        <button type="button" class="pro-pill-item" @click="reloadTriggers">
                          {{ $tp('刷新') }}
                        </button>
                      </div>
                    </div>
                    <div class="pro-toolbar-right">
                      <el-input v-model="triggerKeyword" class="pro-search-pill" clearable :placeholder="$tp('搜索触发器')">
                        <template #prefix><el-icon><Search /></el-icon></template>
                      </el-input>
                    </div>
                  </div>
                  <el-table :data="filteredTriggers" class="pro-table">
                    <el-table-column type="index" :label="$tp('序号')" width="58" />
                    <el-table-column prop="name" :label="$tp('触发器名称')" min-width="115" show-overflow-tooltip />
                    <el-table-column prop="identifier" :label="$tp('监控字段')" min-width="95" />
                    <el-table-column :label="$tp('触发条件')" min-width="95">
                      <template #default="{ row }">{{ $tp(formatCondition(row.conditionOp)) }} {{ row.thresholdX }}</template>
                    </el-table-column>
                    <el-table-column prop="cooldownSeconds" :label="$tp('防抖 (秒)')" width="92" />
                    <el-table-column :label="$tp('是否启用')" width="84">
                      <template #default="{ row }">
                        <span class="pro-status-pill" :class="row.enabled !== 0 ? 'is-green' : 'is-gray'">
                          {{ row.enabled !== 0 ? $tp('启用') : $tp('停用') }}
                        </span>
                      </template>
                    </el-table-column>
                    <el-table-column :label="$tp('操作')" width="68" align="right" fixed="right">
                      <template #default="{ row }">
                        <el-button link type="danger" @click="removeTrigger(row.id)">
                          <el-icon><Delete /></el-icon>
                        </el-button>
                      </template>
                    </el-table-column>
                  </el-table>
                </template>

                <!-- Schedules -->
                <template v-else-if="toSubTab === 'schedules'">
                  <div class="pro-toolbar">
                    <div class="pro-toolbar-left">
                      <el-button class="pro-btn-primary" @click="openScheduleDialog">
                        <el-icon><Plus /></el-icon>
                        <span>{{ $tp('添加定时任务') }}</span>
                      </el-button>
                      <div class="pro-pill-group">
                        <button type="button" class="pro-pill-item" @click="openScheduleLogsDrawer">
                          {{ $tp('执行日志') }}
                        </button>
                        <span class="pro-pill-divider" />
                        <button type="button" class="pro-pill-item" @click="reloadSchedules">
                          {{ $tp('刷新') }}
                        </button>
                      </div>
                    </div>
                    <div class="pro-toolbar-right">
                      <el-input v-model="scheduleKeyword" class="pro-search-pill" clearable :placeholder="$tp('搜索定时任务')">
                        <template #prefix><el-icon><Search /></el-icon></template>
                      </el-input>
                    </div>
                  </div>
                  <el-table :data="filteredSchedules" class="pro-table">
                    <el-table-column type="index" :label="$tp('序号')" width="58" />
                    <el-table-column prop="name" :label="$tp('任务名称')" min-width="120" show-overflow-tooltip />
                    <el-table-column prop="serviceIdentifier" :label="$tp('下发指令')" min-width="95" />
                    <el-table-column prop="triggerTime" :label="$tp('触发时间 (Asia/Shanghai)')" min-width="125" />
                    <el-table-column :label="$tp('周期')" width="84">
                      <template #default="{ row }">{{ $tp(formatCycleType(row.cycleType)) }}</template>
                    </el-table-column>
                    <el-table-column :label="$tp('操作')" width="122" align="right" fixed="right">
                      <template #default="{ row }">
                        <div class="pro-row-actions">
                          <el-button link type="primary" size="small" @click="handleRunScheduleNow(row)">
                            {{ $tp('立即执行') }}
                          </el-button>
                          <el-button link type="danger" @click="removeSchedule(row.id)">
                            <el-icon><Delete /></el-icon>
                          </el-button>
                        </div>
                      </template>
                    </el-table-column>
                  </el-table>
                </template>

                <!-- API Webhook -->
                <template v-else-if="toSubTab === 'webhook'">
                  <div class="pro-toolbar">
                    <div class="pro-section-title">{{ $tp('API Webhook 转发') }}</div>
                    <el-button class="pro-btn-primary" @click="openWebhookDialog">
                      <el-icon><Plus /></el-icon>
                      <span>{{ $tp('新增 Webhook') }}</span>
                    </el-button>
                  </div>
                  <div class="notice-banner" style="margin-bottom: 12px">
                    {{ $tp('仅支持推送至公网合法接口，系统自动拦截内网地址以保障安全。') }}
                  </div>
                  <el-table :data="webhookRoutes" class="pro-table">
                    <el-table-column prop="name" :label="$tp('规则名称')" min-width="150" />
                    <el-table-column :label="$tp('类型')" width="110">
                      <template #default>
                        <span class="pro-status-pill is-blue">{{ $tp('HTTP 推送') }}</span>
                      </template>
                    </el-table-column>
                    <el-table-column :label="$tp('目标地址')" show-overflow-tooltip>
                      <template #default="{ row }">{{ extractRouteTarget(row.configJson) }}</template>
                    </el-table-column>
                    <el-table-column :label="$tp('操作')" width="90" align="right">
                      <template #default="{ row }">
                        <el-button link type="danger" @click="removeRoute(row.id)">
                          <el-icon><Delete /></el-icon>
                        </el-button>
                      </template>
                    </el-table-column>
                  </el-table>
                </template>

                <!-- File Route -->
                <template v-else-if="toSubTab === 'file'">
                  <div class="pro-toolbar">
                    <div class="pro-section-title">{{ $tp('受控对象存储路由') }}</div>
                    <el-button class="pro-btn-primary" @click="openOssRouteDialog">{{ $tp('绑定 OSS 文件路由') }}</el-button>
                  </div>
                  <div class="notice-banner" style="margin-bottom: 12px">
                    {{ $tp('文件通道使用平台对象存储（按租户隔离保存），无需配置本地服务器路径。') }}
                  </div>
                  <el-table :data="ossRoutes" class="pro-table">
                    <el-table-column prop="name" :label="$tp('规则名称')" min-width="160" />
                    <el-table-column :label="$tp('目标地址')" show-overflow-tooltip>
                      <template #default="{ row }">{{ extractRouteTarget(row.configJson) }}</template>
                    </el-table-column>
                    <el-table-column :label="$tp('操作')" width="90" align="right">
                      <template #default="{ row }">
                        <el-button link type="danger" @click="removeRoute(row.id)">
                          <el-icon><Delete /></el-icon>
                        </el-button>
                      </template>
                    </el-table-column>
                  </el-table>
                </template>

                <!-- M2M Linkage -->
                <template v-else-if="toSubTab === 'm2m'">
                  <div class="pro-toolbar">
                    <div class="pro-section-title">{{ $tp('M2M 跨设备联动规则') }}</div>
                    <el-button class="pro-btn-primary" @click="openTriggerDialog(true)">
                      <el-icon><Plus /></el-icon>
                      <span>{{ $tp('新增跨设备联动') }}</span>
                    </el-button>
                  </div>
                  <el-table :data="linkageTriggers" class="pro-table">
                    <el-table-column prop="name" :label="$tp('触发器名称')" min-width="150" />
                    <el-table-column prop="identifier" :label="$tp('监控字段')" width="130" />
                    <el-table-column prop="linkageTargetDeviceId" :label="$tp('目标设备ID')" min-width="160" />
                    <el-table-column prop="linkageServiceIdentifier" :label="$tp('联动指令')" width="140" />
                    <el-table-column :label="$tp('操作')" width="90" align="right">
                      <template #default="{ row }">
                        <el-button link type="danger" @click="removeTrigger(row.id)">
                          <el-icon><Delete /></el-icon>
                        </el-button>
                      </template>
                    </el-table-column>
                  </el-table>
                </template>

                <!-- MQ / DB Phase 4 Spec -->
                <template v-else>
                  <div class="notice-banner">
                    {{ $tp('敬请期待：消息队列与外部数据库同步功能即将上线，当前可先使用 API 推送或文件归档。') }}
                  </div>
                </template>
              </template>

              <!-- record -> Feed -->
              <template v-else-if="recordStage === 'feed'">
                <div class="pro-toolbar">
                  <div class="pro-toolbar-left">
                    <span class="pro-section-title">{{ $tp('静态数据(JSON)') }}</span>
                    <el-select v-model="feedForm.deviceId" clearable :placeholder="$tp('仅校验格式（不写入设备数据）')" style="width: 240px">
                      <el-option v-for="d in productDevices" :key="d.deviceId" :label="`${d.deviceName} (${d.deviceId})`" :value="d.deviceId" />
                    </el-select>
                  </div>
                  <el-button class="pro-btn-primary" @click="runFeedSimulation">
                    {{ $tp('执行模拟上报') }}
                  </el-button>
                </div>
                <div class="shadow-grid">
                  <div>
                    <div class="hint-caption" style="margin-bottom: 6px">{{ $tp('模拟 JSON 数据') }}</div>
                    <div class="pro-dark-terminal" style="min-height: 280px">
                      <el-input v-model="feedForm.jsonText" type="textarea" :rows="13" />
                    </div>
                  </div>
                  <div>
                    <div class="hint-caption" style="margin-bottom: 6px">{{ $tp('仿真回执与触发结果') }}</div>
                    <pre class="pro-dark-terminal" style="min-height: 280px">{{ feedResult ? JSON.stringify(feedResult, null, 2) : $tp('点击“执行模拟上报”查看实时校验、影子对比与触发器结果') }}</pre>
                  </div>
                </div>
              </template>

              <!-- record -> doc -->
              <template v-else>
                <div class="pro-toolbar">
                  <div class="pro-section-title">{{ $tp('自动生成协议对接文档') }}</div>
                  <el-button class="pro-btn-soft" size="small" @click="loadDoc">{{ $tp('刷新文档') }}</el-button>
                </div>
                <table v-if="integrationDoc" class="pro-zebra-table" style="margin-bottom: 14px">
                  <thead>
                    <tr>
                      <th>{{ $tp('参数') }}</th>
                      <th>{{ $tp('说明 / 示例值') }}</th>
                    </tr>
                  </thead>
                  <tbody>
                    <tr><td>{{ $tp('上行 Topic (v3.0)') }}</td><td><code>{{ integrationDoc.upTopic }}</code></td></tr>
                    <tr><td>{{ $tp('下行 Topic (v3.0)') }}</td><td><code>{{ integrationDoc.downTopic }}</code></td></tr>
                    <tr><td>{{ $tp('向下兼容 Topic (v2.2)') }}</td><td><code>vlstream/v2.2/dev/{deviceId}/bus</code></td></tr>
                    <tr><td>{{ $tp('设备接入凭据') }}</td><td>{{ integrationDoc.productKey }}</td></tr>
                  </tbody>
                </table>
                <pre v-if="integrationDoc" class="pro-dark-terminal">{{ JSON.stringify(integrationDoc.samplePayload, null, 2) }}</pre>
                <el-empty v-else :description="$tp('正在生成文档...')" :image-size="48" />
              </template>
            </template>

            <!-- FILE CHANNEL -->
            <template v-else-if="bizChannel === 'file'">
              <template v-if="fileStage === 'from'">
                <div class="pro-kpi-grid cols-3" style="margin-bottom: 16px">
                  <div class="pro-kpi-card">
                    <div class="pro-kpi-badge tone-blue"><el-icon><Document /></el-icon></div>
                    <div>
                      <div class="pro-kpi-label">{{ $tp('已绑定 OSS 路由') }}</div>
                      <div class="pro-kpi-value-row">
                        <span class="pro-kpi-value">{{ ossRoutes.length }}</span>
                        <span class="pro-kpi-unit">{{ $tp('条') }}</span>
                      </div>
                    </div>
                  </div>
                  <div class="pro-kpi-card">
                    <div class="pro-kpi-badge tone-green"><el-icon><CircleCheckFilled /></el-icon></div>
                    <div>
                      <div class="pro-kpi-label">{{ $tp('存储引擎') }}</div>
                      <div class="pro-kpi-value-row">
                        <span class="pro-kpi-value" style="font-size: 16px">{{ $tp('平台对象存储') }}</span>
                      </div>
                    </div>
                  </div>
                </div>
                <div class="notice-banner">
                  {{ $tp('文件通道使用平台对象存储（按租户隔离保存），无需配置本地服务器路径。') }}
                </div>
              </template>
              <template v-else-if="fileStage === 'to'">
                <div class="pro-smart-grid" style="grid-template-columns: repeat(3, minmax(0, 1fr))">
                  <div class="pro-smart-card">
                    <div>
                      <strong style="display: block; margin-bottom: 6px">{{ $tp('平台对象存储') }}</strong>
                      <div class="hint-caption">{{ $tp('使用平台默认受控对象存储与租户隔离前缀') }}</div>
                    </div>
                    <el-button class="pro-btn-primary" style="align-self: flex-start" @click="openOssRouteDialog">
                      {{ $tp('绑定 OSS 文件路由') }}
                    </el-button>
                  </div>
                </div>
              </template>
              <template v-else>
                <div class="notice-banner">
                  {{ $tp('请通过标准文件上传接口或设备事件消息携带文件标识完成文件校验。') }}
                </div>
              </template>
            </template>

            <!-- AUDIO & VIDEO CHANNEL (Decoupled Media Plane) -->
            <template v-else>
              <template v-if="avStage === 'from'">
                <div class="pro-section-title" style="margin-bottom: 12px">{{ $tp('媒体接入') }}</div>
                <div class="notice-banner" style="margin-bottom: 14px">
                  {{ $tp('控制指令由平台统一下发，音视频实时流不占用消息通道。') }}
                </div>
                <table class="pro-zebra-table">
                  <thead>
                    <tr>
                      <th>{{ $tp('参数') }}</th>
                      <th>{{ $tp('配置值') }}</th>
                    </tr>
                  </thead>
                  <tbody>
                    <tr><td>{{ $tp('接入协议') }}</td><td>{{ $tp(formatProtocol(videoIntegration?.mediaProtocol || product.protocolType)) }}</td></tr>
                    <tr><td>{{ $tp('已开通视频能力') }}</td><td>{{ selectedTraits.filter(t => t === 'video_stream' || t === 'ptz_control').map(t => $tp(formatTraitLabel(t))).join('、') || '-' }}</td></tr>
                    <tr><td>{{ $tp('媒体服务器') }}</td><td>WVP + ZLMediaKit</td></tr>
                  </tbody>
                </table>
              </template>

              <template v-else-if="avStage === 'to'">
                <div class="pro-underline-tabs" style="margin-bottom: 14px">
                  <button
                    type="button"
                    class="pro-underline-tab"
                    :class="{ 'is-active': avToSubTab === 'cascade' }"
                    @click="avToSubTab = 'cascade'"
                  >
                    {{ $tp('对接上级平台') }}
                  </button>
                  <button
                    type="button"
                    class="pro-underline-tab"
                    :class="{ 'is-active': avToSubTab === 'nvr' }"
                    @click="avToSubTab = 'nvr'"
                  >
                    {{ $tp('录像存储') }}
                  </button>
                  <button
                    type="button"
                    class="pro-underline-tab"
                    :class="{ 'is-active': avToSubTab === 'restream' }"
                    @click="avToSubTab = 'restream'"
                  >
                    {{ $tp('推流') }}
                  </button>
                </div>

                <div v-if="avToSubTab === 'cascade'">
                  <div class="pro-toolbar">
                    <div class="pro-section-title">{{ $tp('对接上级平台 (国标级联)') }}</div>
                    <el-button class="pro-btn-primary" @click="router.push('/custom/device')">
                      {{ $tp('前往国标级联配置') }}
                    </el-button>
                  </div>
                  <p class="hint-caption" style="margin-bottom: 12px">
                    {{ $tp('上级平台级联复用 WVP 国标级联模块，不再混淆为下级设备接入参数') }}
                  </p>
                  <table v-if="videoIntegration?.gb28181" class="pro-zebra-table">
                    <thead>
                      <tr>
                        <th>{{ $tp('参数') }}</th>
                        <th>{{ $tp('当前服务参数') }}</th>
                      </tr>
                    </thead>
                    <tbody>
                      <tr v-for="(val, key) in videoIntegration.gb28181" :key="key">
                        <td>{{ key }}</td>
                        <td><code>{{ val }}</code></td>
                      </tr>
                    </tbody>
                  </table>
                </div>

                <div v-else-if="avToSubTab === 'nvr'">
                  <div class="notice-banner" style="margin-bottom: 14px">
                    {{ $tp('平台连续录像与保留策略已接入工作台服务商城云存储权益门禁。') }}
                  </div>
                  <el-button class="pro-btn-primary" @click="router.push('/service-mall/cloud-storage')">
                    {{ $tp('前往云存储服务') }}
                  </el-button>
                </div>

                <div v-else>
                  <div class="pro-toolbar">
                    <div class="pro-section-title">{{ $tp('RTMP / SRT 多路转推任务') }}</div>
                    <el-button class="pro-btn-primary" @click="restreamDialog.visible = true">
                      <el-icon><Plus /></el-icon>
                      <span>{{ $tp('新增转推目标') }}</span>
                    </el-button>
                  </div>
                  <el-table :data="videoIntegration?.restreams || []" class="pro-table">
                    <el-table-column prop="name" :label="$tp('任务名称')" min-width="150" />
                    <el-table-column prop="targetRtmpUrl" :label="$tp('目标推流地址')" show-overflow-tooltip />
                    <el-table-column prop="status" :label="$tp('状态')" width="110" />
                    <el-table-column :label="$tp('操作')" width="90" align="right">
                      <template #default="{ row }">
                        <el-button link type="danger" @click="removeRestream(row.id)">
                          <el-icon><Delete /></el-icon>
                        </el-button>
                      </template>
                    </el-table-column>
                  </el-table>
                </div>
              </template>

              <template v-else>
                <div class="notice-banner">
                  {{ $tp('音视频流请前往设备台账“详情面板”实时调阅 WVP / ZLMediaKit 播放器与云台控制。') }}
                </div>
              </template>
            </template>
          </div>
        </div>
      </div>
    </div>

    <!-- Icon Library Picker Dialog -->
    <el-dialog v-model="iconLibraryDialog.visible" :title="$tp('从图标库选择')" width="520px" class="pro-dialog" append-to-body>
      <div class="icon-picker-grid">
        <button
          v-for="preset in iconPresets"
          :key="preset.key"
          type="button"
          class="icon-preset-item"
          :class="{ 'is-selected': product.iconUrl === preset.key }"
          @click="selectPresetIcon(preset.key)"
        >
          <el-icon :size="24"><component :is="preset.comp" /></el-icon>
          <span>{{ $tp(preset.label) }}</span>
        </button>
      </div>
    </el-dialog>

    <!-- TSL Schema JSON Preview Dialog -->
    <el-dialog v-model="tslJsonDialog.visible" :title="$tp('物模型 TSL Schema')" width="680px" class="pro-dialog" append-to-body>
      <pre class="pro-dark-terminal" style="max-height: 440px">{{ JSON.stringify(tsl, null, 2) }}</pre>
      <template #footer>
        <el-button class="pro-btn-confirm" @click="tslJsonDialog.visible = false">{{ $tp('关闭') }}</el-button>
      </template>
    </el-dialog>

    <!-- TCP Tag Spec Reference Dialog -->
    <el-dialog v-model="tagSpecDialogVisible" :title="$tp('协议标签规则')" width="660px" class="pro-dialog" append-to-body>
      <table class="pro-zebra-table">
        <thead>
          <tr>
            <th>{{ $tp('类型') }}</th>
            <th>{{ $tp('标签示例') }}</th>
            <th>{{ $tp('说明') }}</th>
          </tr>
        </thead>
        <tbody>
          <tr><td>{{ $tp('数据头标签') }}</td><td>[H:数据] / [HE:HEX]</td><td>{{ $tp('识别数据包起始标识（字符/HEX）') }}</td></tr>
          <tr><td>{{ $tp('分隔符标签') }}</td><td>[S:数据] / [SE:HEX] / [SN[长度]]</td><td>{{ $tp('字段分隔字符或固定跳过字节数') }}</td></tr>
          <tr><td>{{ $tp('数据标签') }}</td><td>[D?] / [STR?] / [D[长度]] / [GPS]</td><td>{{ $tp('提取变长十进制、字符串、定长数值与坐标') }}</td></tr>
          <tr><td>{{ $tp('结束符标签') }}</td><td>[TE:0D0A] / [CRC16] / [CRC8]</td><td>{{ $tp('报文结束符及校验位（低位在前，高位在后）') }}</td></tr>
        </tbody>
      </table>
    </el-dialog>

    <!-- Property Dialog -->
    <el-dialog v-model="propDialog.visible" :title="$tp('属性定义')" width="480px" class="pro-dialog" append-to-body>
      <el-form label-width="100px">
        <el-form-item :label="$tp('标识符')" required><el-input v-model="propDialog.form.identifier" /></el-form-item>
        <el-form-item :label="$tp('属性名称')" required><el-input v-model="propDialog.form.name" /></el-form-item>
        <el-form-item :label="$tp('数据类型')">
          <el-select v-model="propDialog.form.dataType" style="width: 100%">
            <el-option label="DOUBLE" value="DOUBLE" />
            <el-option label="FLOAT" value="FLOAT" />
            <el-option label="INT" value="INT" />
            <el-option label="NUMERIC" value="NUMERIC" />
            <el-option label="BOOL" value="BOOL" />
            <el-option label="STRING" value="STRING" />
            <el-option label="ENUM" value="ENUM" />
          </el-select>
        </el-form-item>
        <el-form-item :label="$tp('读写权限')">
          <el-select v-model="propDialog.form.accessMode" style="width: 100%">
            <el-option :label="$tp('只读 (r)')" value="r" />
            <el-option :label="$tp('读写 (rw)')" value="rw" />
          </el-select>
        </el-form-item>
        <el-form-item :label="$tp('最小值')"><el-input-number v-model="propDialog.form.min" /></el-form-item>
        <el-form-item :label="$tp('最大值')"><el-input-number v-model="propDialog.form.max" /></el-form-item>
        <el-form-item :label="$tp('单位')"><el-input v-model="propDialog.form.unit" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button class="pro-btn-cancel" @click="propDialog.visible = false">{{ $tp('取消') }}</el-button>
        <el-button class="pro-btn-confirm" @click="savePropDialog">{{ $tp('确定') }}</el-button>
      </template>
    </el-dialog>

    <!-- Event Dialog -->
    <el-dialog v-model="eventDialog.visible" :title="$tp('新增事件')" width="460px" class="pro-dialog" append-to-body>
      <el-form label-width="100px">
        <el-form-item :label="$tp('标识符')" required><el-input v-model="eventDialog.form.identifier" /></el-form-item>
        <el-form-item :label="$tp('事件名称')" required><el-input v-model="eventDialog.form.name" /></el-form-item>
        <el-form-item :label="$tp('事件级别')">
          <el-select v-model="eventDialog.form.level" style="width: 100%">
            <el-option label="info" value="info" />
            <el-option label="alert" value="alert" />
            <el-option label="error" value="error" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button class="pro-btn-cancel" @click="eventDialog.visible = false">{{ $tp('取消') }}</el-button>
        <el-button class="pro-btn-confirm" @click="saveEventDialog">{{ $tp('确定') }}</el-button>
      </template>
    </el-dialog>

    <!-- Service Dialog -->
    <el-dialog v-model="serviceDialog.visible" :title="$tp('新增控制指令')" width="460px" class="pro-dialog" append-to-body>
      <el-form label-width="100px">
        <el-form-item :label="$tp('指令标识')" required><el-input v-model="serviceDialog.form.identifier" /></el-form-item>
        <el-form-item :label="$tp('指令名称')" required><el-input v-model="serviceDialog.form.name" /></el-form-item>
        <el-form-item :label="$tp('调用方式')">
          <el-select v-model="serviceDialog.form.callType" style="width: 100%">
            <el-option label="sync" value="sync" />
            <el-option label="async" value="async" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button class="pro-btn-cancel" @click="serviceDialog.visible = false">{{ $tp('取消') }}</el-button>
        <el-button class="pro-btn-confirm" @click="saveServiceDialog">{{ $tp('确定') }}</el-button>
      </template>
    </el-dialog>

    <!-- Add Trigger Dialog (Grouped by §3 spec: 基本信息 / 触发条件 / 通知设置 / 联动及转发) -->
    <el-dialog v-model="triggerDialog.visible" :title="$tp('添加触发器')" width="620px" class="pro-dialog" append-to-body>
      <el-form label-width="115px">
        <div class="pro-section-title" style="margin-bottom: 12px">{{ $tp('基本信息') }}</div>
        <el-form-item :label="$tp('触发器名称')" required>
          <el-input v-model="triggerDialog.form.name" />
        </el-form-item>

        <div class="pro-section-title" style="margin: 16px 0 12px">{{ $tp('触发条件') }}</div>
        <el-form-item :label="$tp('监控字段')" required>
          <el-select v-model="triggerDialog.form.identifier" style="width: 100%">
            <el-option v-for="p in tsl.properties" :key="p.identifier" :label="`${p.name} (${p.identifier})`" :value="p.identifier" />
          </el-select>
        </el-form-item>
        <el-form-item :label="$tp('条件规则')">
          <div class="meta-row" style="width: 100%">
            <el-select v-model="triggerDialog.form.conditionOp" style="width: 170px">
              <el-option :label="$tp('数值高于 X')" value="GT" />
              <el-option :label="$tp('数值低于 X')" value="LT" />
              <el-option :label="$tp('超出区间')" value="OUT_OF_RANGE" />
              <el-option :label="$tp('等于 X')" value="EQ" />
            </el-select>
            <el-input-number v-model="triggerDialog.form.thresholdX" />
          </div>
        </el-form-item>
        <el-form-item :label="$tp('持续分钟')">
          <div class="meta-row">
            <el-input-number v-model="triggerDialog.form.durationMinutes" :min="0" />
            <span class="hint-caption">{{ $tp('防抖冷却 (秒)') }}：</span>
            <el-input-number v-model="triggerDialog.form.cooldownSeconds" :min="0" />
          </div>
        </el-form-item>

        <div class="pro-section-title" style="margin: 16px 0 12px">{{ $tp('联动及转发') }}</div>
        <el-form-item :label="$tp('是否启用联动')">
          <el-radio-group v-model="triggerDialog.linkage">
            <el-radio :value="true">{{ $tp('是') }}</el-radio>
            <el-radio :value="false">{{ $tp('否') }}</el-radio>
          </el-radio-group>
        </el-form-item>
        <template v-if="triggerDialog.linkage">
          <el-form-item :label="$tp('目标设备ID')"><el-input v-model="triggerDialog.form.linkageTargetDeviceId" /></el-form-item>
          <el-form-item :label="$tp('联动指令')"><el-input v-model="triggerDialog.form.linkageServiceIdentifier" /></el-form-item>
        </template>
      </el-form>
      <template #footer>
        <el-button class="pro-btn-cancel" @click="triggerDialog.visible = false">{{ $tp('取消') }}</el-button>
        <el-button class="pro-btn-confirm" @click="submitTrigger">{{ $tp('确定') }}</el-button>
      </template>
    </el-dialog>

    <!-- Alarm Logs Drawer -->
    <el-drawer v-model="alarmDrawer.visible" :title="$tp('报警记录')" size="68%" class="pro-drawer">
      <div class="pro-toolbar">
        <div class="pro-toolbar-left" />
        <el-input v-model="alarmDrawer.keyword" class="pro-search-pill" clearable :placeholder="$tp('搜索设备ID / 报警内容')">
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
      </div>
      <el-table :data="filteredAlarmLogs" class="pro-table">
        <el-table-column type="index" :label="$tp('序号')" width="68" />
        <el-table-column prop="deviceId" :label="$tp('设备ID')" width="150" />
        <el-table-column prop="identifier" :label="$tp('监控字段')" width="120" />
        <el-table-column prop="triggerValue" :label="$tp('触发值')" width="100" />
        <el-table-column prop="alarmMessage" :label="$tp('报警内容')" show-overflow-tooltip />
        <el-table-column prop="createdAt" :label="$tp('报警时间')" width="170" />
      </el-table>
    </el-drawer>

    <!-- Schedule Dialog (Complete with 下发指令 + JSON payload + Asia/Shanghai cycle box) -->
    <el-dialog v-model="scheduleDialog.visible" :title="$tp('添加定时任务')" width="560px" class="pro-dialog" append-to-body>
      <el-form label-width="115px">
        <el-form-item :label="$tp('任务名称')" required><el-input v-model="scheduleDialog.form.name" /></el-form-item>
        <el-form-item :label="$tp('循环设置')">
          <div class="pro-stage-pills" style="margin-bottom: 0">
            <button
              v-for="cy in cycleOptions"
              :key="cy.value"
              type="button"
              class="pro-stage-pill"
              :class="{ 'is-active': scheduleDialog.form.cycleType === cy.value }"
              @click="scheduleDialog.form.cycleType = cy.value"
            >
              {{ $tp(cy.label) }}
            </button>
          </div>
        </el-form-item>
        <el-form-item :label="$tp('触发时间')">
          <div class="schedule-box">
            <el-input v-model="scheduleDialog.form.triggerTime" placeholder="08:00:00" style="width: 180px" />
            <span class="hint-caption">{{ $tp('固定时区') }}：Asia/Shanghai</span>
          </div>
        </el-form-item>
        <el-form-item :label="$tp('下发指令')" required>
          <el-select v-model="scheduleDialog.form.serviceIdentifier" style="width: 100%">
            <el-option v-for="s in tsl.services" :key="s.identifier" :label="`${s.name} (${s.identifier})`" :value="s.identifier" />
          </el-select>
        </el-form-item>
        <el-form-item :label="$tp('下发参数 (JSON)')">
          <el-input v-model="scheduleDialog.form.commandPayloadJson" type="textarea" :rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button class="pro-btn-cancel" @click="scheduleDialog.visible = false">{{ $tp('取消') }}</el-button>
        <el-button class="pro-btn-confirm" @click="submitSchedule">{{ $tp('确定') }}</el-button>
      </template>
    </el-dialog>

    <!-- Schedule Execution Logs Drawer -->
    <el-drawer v-model="scheduleLogDrawer.visible" :title="$tp('定时任务执行日志')" size="64%" class="pro-drawer">
      <el-table v-loading="scheduleLogDrawer.loading" :data="scheduleLogDrawer.logs" class="pro-table">
        <el-table-column type="index" :label="$tp('序号')" width="68" />
        <el-table-column prop="taskId" :label="$tp('任务ID')" width="150" show-overflow-tooltip />
        <el-table-column prop="deviceId" :label="$tp('设备ID')" width="140" show-overflow-tooltip />
        <el-table-column prop="commandMessageId" :label="$tp('指令流水号')" width="160" show-overflow-tooltip />
        <el-table-column prop="status" :label="$tp('状态')" width="100">
          <template #default="{ row }">
            <span class="pro-status-pill" :class="row.status === 'DISPATCHED' || row.status === 'SUCCESS' ? 'is-green' : (row.status === 'FAILED' ? 'is-red' : 'is-amber')">
              {{ $tp(formatDispatchStatus(row.status)) }}
            </span>
          </template>
        </el-table-column>
        <el-table-column prop="errorMessage" :label="$tp('说明')" show-overflow-tooltip />
        <el-table-column prop="executedAt" :label="$tp('执行时间')" width="170" />
      </el-table>
    </el-drawer>

    <!-- Webhook Dialog -->
    <el-dialog v-model="webhookDialog.visible" :title="$tp('新增 API Webhook 转发')" width="480px" class="pro-dialog" append-to-body>
      <el-form label-width="100px">
        <el-form-item :label="$tp('规则名称')" required><el-input v-model="webhookDialog.name" /></el-form-item>
        <el-form-item label="URL" required><el-input v-model="webhookDialog.url" placeholder="https://example.com/hook" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button class="pro-btn-cancel" @click="webhookDialog.visible = false">{{ $tp('取消') }}</el-button>
        <el-button class="pro-btn-confirm" @click="submitWebhook">{{ $tp('确定') }}</el-button>
      </template>
    </el-dialog>

    <!-- Sandbox Codec Dialog (NO .so/.dll allowed!) -->
    <el-dialog v-model="codecDialog.visible" :title="$tp('新建解释器')" width="620px" class="pro-dialog" append-to-body>
      <el-form label-width="100px">
        <el-form-item :label="$tp('解释器名称')" required><el-input v-model="codecDialog.form.name" /></el-form-item>
        <el-form-item :label="$tp('编解码类型')">
          <el-select v-model="codecDialog.form.codecType" style="width: 100%">
            <el-option :label="$tp('JSONPath 映射')" value="JSONPATH" />
            <el-option :label="$tp('受限沙箱脚本 (Lua/JS)')" value="SANDBOX_SCRIPT" />
          </el-select>
        </el-form-item>
        <el-form-item :label="$tp('编辑模式')">
          <el-radio-group v-model="codecDialog.mode">
            <el-radio value="online">{{ $tp('在线编辑') }}</el-radio>
            <el-radio value="upload">{{ $tp('上传脚本文件') }}</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item v-if="codecDialog.mode === 'upload'" :label="$tp('选择文件')">
          <div class="codec-dropzone" @click="triggerCodecFileUpload">
            <el-icon :size="24" color="#2468f2"><UploadFilled /></el-icon>
            <span>{{ $tp('点击选择受限规则脚本，仅支持 .json / .js（永久禁止 .so / .dll）') }}</span>
          </div>
          <input
            ref="codecFileInputRef"
            type="file"
            accept=".json,.js,.txt"
            style="display: none"
            @change="onCodecFileSelected"
          />
        </el-form-item>
        <el-form-item :label="$tp('脚本 / 映射')">
          <div class="pro-dark-terminal" style="width: 100%">
            <el-input
              v-model="codecDialog.form.scriptContent"
              type="textarea"
              :rows="8"
              placeholder='{"temperature": "$.payload.temp", "humidity": "$.payload.hum"}'
            />
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button class="pro-btn-cancel" @click="codecDialog.visible = false">{{ $tp('取消') }}</el-button>
        <el-button class="pro-btn-confirm" @click="submitCodec">{{ $tp('确定') }}</el-button>
      </template>
    </el-dialog>

    <!-- Restream Dialog -->
    <el-dialog v-model="restreamDialog.visible" :title="$tp('新增多路转推目标')" width="480px" class="pro-dialog" append-to-body>
      <el-form label-width="100px">
        <el-form-item :label="$tp('任务名称')" required><el-input v-model="restreamDialog.name" /></el-form-item>
        <el-form-item :label="$tp('RTMP 地址')" required><el-input v-model="restreamDialog.url" placeholder="rtmp://live.example.com/app/stream" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button class="pro-btn-cancel" @click="restreamDialog.visible = false">{{ $tp('取消') }}</el-button>
        <el-button class="pro-btn-confirm" @click="submitRestream">{{ $tp('确定') }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import '@/assets/style/pro-design.scss'
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  Camera,
  CircleCheckFilled,
  Connection,
  Cpu,
  Delete,
  Document,
  EditPen,
  FolderOpened,
  Grid,
  Loading,
  Monitor,
  Odometer,
  Plus,
  RefreshRight,
  Search,
  SwitchButton,
  UploadFilled,
  VideoCamera
} from '@element-plus/icons-vue'
import {
  createIotRestream,
  deleteIotCodec,
  deleteIotRestream,
  deleteIotRoute,
  deleteIotSchedule,
  deleteIotTrigger,
  generateIotModelDescriptionWithOortCloud,
  getIotIntegrationDoc,
  getIotProductTsl,
  getIotVideoIntegration,
  listIotAlarmLogs,
  listIotCodecs,
  listIotDevices,
  listIotRoutes,
  listIotScheduleLogs,
  listIotSchedules,
  listIotTraits,
  listIotTriggers,
  publishIotProductTsl,
  runIotScheduleNow,
  saveIotCodec,
  saveIotProductTsl,
  saveIotRoute,
  saveIotSchedule,
  saveIotTrigger,
  simulateIotFeed,
  updateIotProduct
} from '@/api/proIot'
import {
  PROTOCOL_OPTIONS,
  extractRouteTarget,
  formatCallType,
  formatCodecDirection,
  formatCodecType,
  formatCondition,
  formatCycleType,
  formatDataType,
  formatAccessMode,
  formatDispatchStatus,
  formatProtocol,
  formatTraitLabel,
  normalizeProtocolValue
} from '@/utils/proLabels'
import { translatePhrase as tp } from '@/i18n'

defineOptions({ name: 'DeviceModelEditor' })

const route = useRoute()
const router = useRouter()
const productId = computed(() => String(route.params.id || ''))

const editorTabs = [
  { key: 'info', label: '元件详情' },
  { key: 'tsl', label: '创建主表' },
  { key: 'shadow', label: '创建状态表' },
  { key: 'control', label: '控制面板' },
  { key: 'biz', label: '业务' }
]

const bizChannelOptions = [
  { key: 'record', label: '记录' },
  { key: 'file', label: '文件' },
  { key: 'av', label: '音视频' }
]

const recordToTabs = [
  { key: 'triggers', label: '触发器' },
  { key: 'schedules', label: '定时任务' },
  { key: 'webhook', label: 'API' },
  { key: 'file', label: '文件' },
  { key: 'm2m', label: 'M2M' },
  { key: 'mq', label: 'MQ' },
  { key: 'db', label: '数据库' }
]

const cycleOptions = [
  { label: '每天', value: 'DAILY' },
  { label: '每周', value: 'WEEKLY' },
  { label: '每月', value: 'MONTHLY' }
]

const iconPresets = [
  { key: 'icon:camera', label: '视觉摄像机', comp: VideoCamera },
  { key: 'icon:ptz', label: '云台球机', comp: Camera },
  { key: 'icon:sensor', label: '环境传感器', comp: Odometer },
  { key: 'icon:gateway', label: '边缘网关', comp: Connection },
  { key: 'icon:switch', label: '智能开关', comp: SwitchButton },
  { key: 'icon:cpu', label: '边缘算力盒', comp: Cpu },
  { key: 'icon:monitor', label: '终端大屏', comp: Monitor },
  { key: 'icon:grid', label: '通用元件', comp: Grid }
]

const loading = ref(false)
const activeTab = ref('info')
const activeBizDeviceId = ref('')
const bizChannel = ref('record')
const recordStage = ref('from')
const fileStage = ref('from')
const avStage = ref('from')
const recordFromSubTab = ref('codec')
const toSubTab = ref('triggers')
const avToSubTab = ref('cascade')
const selectedProtocol = ref('mqtt')

const product = ref({})
const coverImages = ref([])
const coverInputRef = ref(null)
const iconInputRef = ref(null)
const codecFileInputRef = ref(null)

const tsl = ref({ properties: [], events: [], services: [] })
const allTraits = ref([])
const selectedTraits = ref([])
const propKeyword = ref('')
const selectedPropRows = ref([])

const productDevices = ref([])
const codecs = ref([])
const triggers = ref([])
const triggerKeyword = ref('')
const schedules = ref([])
const scheduleKeyword = ref('')
const routes = ref([])
const integrationDoc = ref(null)
const videoIntegration = ref(null)
const feedResult = ref(null)
const selectedProtoTags = ref([])

const iconLibraryDialog = reactive({ visible: false })
const tslJsonDialog = reactive({ visible: false })
const tagSpecDialogVisible = ref(false)

const feedForm = reactive({ deviceId: '', jsonText: '{}' })
const propDialog = reactive({ visible: false, editIndex: -1, form: { identifier: '', name: '', dataType: 'DOUBLE', accessMode: 'r', min: 0, max: 100, unit: '' } })
const eventDialog = reactive({ visible: false, form: { identifier: '', name: '', level: 'info' } })
const serviceDialog = reactive({ visible: false, form: { identifier: '', name: '', callType: 'sync' } })
const triggerDialog = reactive({ visible: false, linkage: false, form: { name: '', identifier: '', conditionOp: 'GT', thresholdX: 30, durationMinutes: 0, cooldownSeconds: 60, linkageTargetDeviceId: '', linkageServiceIdentifier: '' } })
const alarmDrawer = reactive({ visible: false, keyword: '', logs: [] })
const scheduleDialog = reactive({ visible: false, form: { name: '', serviceIdentifier: '', commandPayloadJson: '{}', cycleType: 'DAILY', triggerTime: '08:00:00' } })
const scheduleLogDrawer = reactive({ visible: false, loading: false, logs: [] })
const webhookDialog = reactive({ visible: false, name: '', url: '' })
const codecDialog = reactive({ visible: false, mode: 'online', form: { name: '', codecType: 'JSONPATH', direction: 'BOTH', scriptContent: '' } })
const restreamDialog = reactive({ visible: false, name: '', url: '' })

const emptyCoverSlots = computed(() => Math.max(0, 5 - coverImages.value.length))

const filteredProperties = computed(() => {
  const kw = propKeyword.value.trim().toLowerCase()
  const list = tsl.value.properties || []
  if (!kw) return list
  return list.filter(p =>
    String(p.identifier || '').toLowerCase().includes(kw) ||
    String(p.name || '').toLowerCase().includes(kw)
  )
})

const writableProperties = computed(() => (tsl.value.properties || []).filter(p => p.accessMode === 'rw'))

const filteredTriggers = computed(() => {
  const kw = triggerKeyword.value.trim().toLowerCase()
  if (!kw) return triggers.value
  return triggers.value.filter(t =>
    String(t.name || '').toLowerCase().includes(kw) ||
    String(t.identifier || '').toLowerCase().includes(kw)
  )
})

const filteredSchedules = computed(() => {
  const kw = scheduleKeyword.value.trim().toLowerCase()
  if (!kw) return schedules.value
  return schedules.value.filter(s =>
    String(s.name || '').toLowerCase().includes(kw) ||
    String(s.serviceIdentifier || '').toLowerCase().includes(kw)
  )
})

const filteredAlarmLogs = computed(() => {
  const kw = alarmDrawer.keyword.trim().toLowerCase()
  if (!kw) return alarmDrawer.logs
  return alarmDrawer.logs.filter(l =>
    String(l.deviceId || '').toLowerCase().includes(kw) ||
    String(l.alarmMessage || '').toLowerCase().includes(kw)
  )
})

const webhookRoutes = computed(() => routes.value.filter(r => r.routeType === 'API_WEBHOOK'))
const ossRoutes = computed(() => routes.value.filter(r => r.routeType === 'OSS_FILE'))
const linkageTriggers = computed(() => triggers.value.filter(t => Number(t.linkageEnabled) === 1))

const currentStageOptions = computed(() => {
  if (bizChannel.value === 'record') {
    return [
      { key: 'from', label: 'From' },
      { key: 'to', label: 'To' },
      { key: 'feed', label: 'Feed' },
      { key: 'doc', label: 'doc' }
    ]
  }
  return [
    { key: 'from', label: 'From' },
    { key: 'to', label: 'To' },
    { key: 'feed', label: 'Feed' }
  ]
})

const activeStageModel = computed(() => {
  if (bizChannel.value === 'record') return recordStage.value
  if (bizChannel.value === 'file') return fileStage.value
  return avStage.value
})

const activeProtocolGroups = computed(() => {
  if (bizChannel.value === 'file') {
    return [
      {
        groupName: '受控对象存储',
        items: [
          { key: 'oss_signed', label: 'HTTPS 签名上传' },
          { key: 'mqtt_image', label: 'MQTT 事件图片回传' }
        ]
      }
    ]
  }
  if (bizChannel.value === 'av') {
    return [
      {
        groupName: '媒体接入协议',
        items: [
          { key: 'av_vlstream', label: 'VLStream 协议' },
          { key: 'av_gb28181', label: 'GB/T 28181 国标' },
          { key: 'av_rtsp', label: 'RTSP 拉流' },
          { key: 'av_onvif', label: 'ONVIF 协议' },
          { key: 'av_rtmp', label: 'RTMP 推流' }
        ]
      }
    ]
  }
  return [
    {
      groupName: '标准协议',
      items: [
        { key: 'mqtt', label: 'MQTT 协议' },
        { key: 'mb_rtu', label: 'Modbus RTU' },
        { key: 'mb_tcp', label: 'Modbus TCP' },
        { key: 'coap', label: 'CoAP 协议' }
      ]
    },
    {
      groupName: '自定义协议',
      items: [
        { key: 'tcp', label: 'TCP 协议' },
        { key: 'http', label: 'HTTP 协议' },
        { key: 'udp', label: 'UDP 协议' },
        { key: 'tcp_json', label: 'TCP JSON 协议' }
      ]
    }
  ]
})

const defaultSchemaViews = [
  { key: 'detail', title: '设备详情总览', sub: '实时属性与基本信息' },
  { key: 'telemetry', title: '实时遥测曲线', sub: '时序采样趋势图' },
  { key: 'shadow', title: '影子状态监控', sub: '上报与期望值对比' }
]

const secondarySchemaViews = computed(() => {
  const list = [
    { key: 'control', title: '控制面板视图', sub: '服务指令与可写属性', tab: 'control' },
    { key: 'alarms', title: '告警触发视图', sub: '阈值触发器与记录', tab: 'biz', subTab: 'triggers' }
  ]
  if (selectedTraits.value.includes('video_stream') || selectedTraits.value.includes('ptz_control')) {
    list.push({ key: 'av', title: '音视频与云台视图', sub: '实时视频与云台控制', tab: 'biz', channel: 'av' })
  }
  return list
})

const shadowSchemaPreview = computed(() => {
  const reported = {}
  const desired = {}
  for (const p of tsl.value.properties || []) {
    reported[p.identifier] = p.dataType === 'BOOL' ? false : 0
    if (p.accessMode === 'rw') desired[p.identifier] = reported[p.identifier]
  }
  return JSON.stringify({ reported, desired, delta: {} }, null, 2)
})

function isImageUrl(val) {
  return typeof val === 'string' && (val.startsWith('http://') || val.startsWith('https://') || val.startsWith('data:image/') || val.startsWith('/'))
}

function resolveIconComp(key) {
  const found = iconPresets.find(i => i.key === key)
  return found ? found.comp : Cpu
}

function formatShortDate(val) {
  return val ? String(val).slice(0, 10) : '-'
}

function selectBizDevice(deviceId) {
  activeBizDeviceId.value = deviceId
  feedForm.deviceId = deviceId
}

function switchBizChannel(ch) {
  bizChannel.value = ch
  selectedProtocol.value = ch === 'file' ? 'oss_signed' : (ch === 'av' ? 'av_vlstream' : 'mqtt')
}

function selectStage(stage) {
  if (bizChannel.value === 'record') recordStage.value = stage
  else if (bizChannel.value === 'file') fileStage.value = stage
  else avStage.value = stage
}

function triggerCoverUpload() {
  coverInputRef.value?.click()
}

function onCoverFileSelected(event) {
  const file = event.target?.files?.[0]
  if (event.target) event.target.value = ''
  if (!file) return
  if (!['image/jpeg', 'image/png'].includes(file.type)) {
    ElMessage.warning(tp('仅支持 JPG / JPEG / PNG 格式图片'))
    return
  }
  if (file.size > 5 * 1024 * 1024) {
    ElMessage.warning(tp('图片大小不能超过 5MB'))
    return
  }
  const reader = new FileReader()
  reader.onload = () => {
    if (typeof reader.result === 'string' && coverImages.value.length < 5) {
      coverImages.value.push(reader.result)
    }
  }
  reader.readAsDataURL(file)
}

function removeCoverImage(idx) {
  coverImages.value.splice(idx, 1)
}

function triggerIconUpload() {
  iconInputRef.value?.click()
}

function onIconFileSelected(event) {
  const file = event.target?.files?.[0]
  if (event.target) event.target.value = ''
  if (!file) return
  if (!['image/jpeg', 'image/png'].includes(file.type)) {
    ElMessage.warning(tp('仅支持 JPG / JPEG / PNG 格式图片'))
    return
  }
  if (file.size > 2 * 1024 * 1024) {
    ElMessage.warning(tp('图标大小不能超过 2MB'))
    return
  }
  const reader = new FileReader()
  reader.onload = () => {
    if (typeof reader.result === 'string') {
      product.value.iconUrl = reader.result
    }
  }
  reader.readAsDataURL(file)
}

function selectPresetIcon(key) {
  product.value.iconUrl = key
  iconLibraryDialog.visible = false
}

function appendDetailSnippet(snippet) {
  product.value.detailHtml = `${product.value.detailHtml || ''}${snippet}`
}

function findPropIndex(row, fallback = 0) {
  const idx = (tsl.value.properties || []).findIndex(p => p.identifier === row.identifier)
  return idx >= 0 ? idx : fallback
}

function onPropSelectionChange(rows) {
  selectedPropRows.value = Array.isArray(rows) ? rows : []
}

function deleteSelectedProps() {
  if (!selectedPropRows.value.length) return
  const removeIds = new Set(selectedPropRows.value.map(r => r.identifier))
  tsl.value.properties = (tsl.value.properties || []).filter(p => !removeIds.has(p.identifier))
  selectedPropRows.value = []
}

function handleViewCardAction(cmd) {
  if (cmd === 'json') {
    tslJsonDialog.visible = true
    return
  }
  const firstDev = productDevices.value[0]
  if (!firstDev?.deviceId) {
    ElMessage.warning(tp('当前模型下暂无已注册设备，请先在设备台账注册设备'))
    return
  }
  router.push(`/iot-devices/${encodeURIComponent(firstDev.deviceId)}`)
}

function handleSecondaryViewClick(card) {
  activeTab.value = card.tab
  if (card.channel) switchBizChannel(card.channel)
  if (card.subTab) {
    recordStage.value = 'to'
    toSubTab.value = card.subTab
  }
}

function appendProtoTag(tag) {
  selectedProtoTags.value.push(tag)
}

async function copyText(txt) {
  try {
    await navigator.clipboard.writeText(txt)
    ElMessage.success(tp('已复制到剪贴板'))
  } catch {
    ElMessage.info(tp('请手动复制预览内容'))
  }
}

async function loadAll() {
  loading.value = true
  try {
    const [tslRes, traitsRes, devRes, codecRes, trigRes, schedRes, routeRes, docRes, avRes] = await Promise.allSettled([
      getIotProductTsl(productId.value),
      listIotTraits(),
      listIotDevices({ productId: productId.value }),
      listIotCodecs(productId.value),
      listIotTriggers(productId.value),
      listIotSchedules(productId.value),
      listIotRoutes(productId.value),
      getIotIntegrationDoc(productId.value),
      getIotVideoIntegration(productId.value)
    ])
    if (tslRes.status === 'fulfilled' && tslRes.value?.data) {
      product.value = tslRes.value.data.product || {}
      product.value.protocolType = normalizeProtocolValue(product.value.protocolType)
      try {
        const parsed = JSON.parse(product.value.coverImagesJson || '[]')
        coverImages.value = Array.isArray(parsed) ? parsed.slice(0, 5) : []
      } catch {
        coverImages.value = []
      }
      tsl.value = tslRes.value.data.tsl || { properties: [], events: [], services: [] }
      selectedTraits.value = Array.isArray(tslRes.value.data.traitCodes) ? tslRes.value.data.traitCodes : []
      const sample = {}
      for (const p of tsl.value.properties || []) {
        if (p.dataType === 'BOOL') {
          sample[p.identifier] = true
        } else if (p.dataType === 'STRING') {
          sample[p.identifier] = 'ok'
        } else if (p.dataType === 'JSON') {
          sample[p.identifier] = {}
        } else if (p.dataType === 'ENUM') {
          const enumKeys = Object.keys(p.specs?.enumMap || {})
          sample[p.identifier] = enumKeys.length ? enumKeys[0] : 'default'
        } else {
          const min = p.specs?.min !== undefined && p.specs?.min !== null && p.specs?.min !== '' ? Number(p.specs.min) : null
          const max = p.specs?.max !== undefined && p.specs?.max !== null && p.specs?.max !== '' ? Number(p.specs.max) : null
          let val = 25
          if (min !== null && max !== null) {
            if (val < min || val > max) val = Math.round(((min + max) / 2) * 10) / 10
          } else if (min !== null && val < min) {
            val = min
          } else if (max !== null && val > max) {
            val = max
          }
          sample[p.identifier] = val
        }
      }
      feedForm.jsonText = JSON.stringify(sample, null, 2)
    }
    if (traitsRes.status === 'fulfilled') allTraits.value = traitsRes.value?.data || []
    if (devRes.status === 'fulfilled') productDevices.value = devRes.value?.data || []
    if (codecRes.status === 'fulfilled') codecs.value = codecRes.value?.data || []
    if (trigRes.status === 'fulfilled') triggers.value = trigRes.value?.data || []
    if (schedRes.status === 'fulfilled') schedules.value = schedRes.value?.data || []
    if (routeRes.status === 'fulfilled') routes.value = routeRes.value?.data || []
    if (docRes.status === 'fulfilled') integrationDoc.value = docRes.value?.data || null
    if (avRes.status === 'fulfilled') videoIntegration.value = avRes.value?.data || null
  } finally {
    loading.value = false
  }
}

async function saveProductInfo() {
  product.value.coverImagesJson = JSON.stringify(coverImages.value)
  await updateIotProduct(productId.value, product.value)
  ElMessage.success(tp('模型基本信息已保存'))
}

const aiGeneratingSummary = ref(false)

async function handleGenerateDetailSummary() {
  const modelName = String(product.value?.name || '').trim()
  if (!modelName) {
    ElMessage.warning(tp('请输入设备模型名称'))
    return
  }
  aiGeneratingSummary.value = true
  try {
    const res = await generateIotModelDescriptionWithOortCloud({
      name: modelName,
      nodeType: product.value.nodeType,
      protocolType: product.value.protocolType,
      traitCodes: selectedTraits.value,
      existingText: product.value.description,
      maxLength: 500,
      scene: 'DETAIL_SUMMARY'
    })
    if (res?.data?.text) {
      product.value.description = res.data.text
      ElMessage.success(tp('已通过 OortCloud 生成描述'))
    }
  } catch (err) {
    const msg = String(err?.message || '')
    ElMessage.warning(
      msg.includes('OortCloud')
        ? tp('请先点击右上角 OortCloud 完成登录授权，或在「大模型管理」中授权 OortCloud')
        : (msg || tp('生成描述失败'))
    )
  } finally {
    aiGeneratingSummary.value = false
  }
}

async function onTraitsChanged() {
  await saveAllDraft()
  await loadAll()
}

async function saveAllDraft() {
  product.value.coverImagesJson = JSON.stringify(coverImages.value)
  await updateIotProduct(productId.value, product.value)
  await saveIotProductTsl(productId.value, {
    tslJson: JSON.stringify(tsl.value),
    traitCodes: selectedTraits.value
  })
  ElMessage.success(tp('草稿已保存'))
}

async function handlePublish() {
  await saveAllDraft()
  await publishIotProductTsl(productId.value)
  ElMessage.success(tp('物模型版本已发布'))
  await loadAll()
}

function openPropDialog(row = null, idx = -1) {
  propDialog.editIndex = idx
  propDialog.form = row
    ? { identifier: row.identifier, name: row.name, dataType: row.dataType, accessMode: row.accessMode || 'r', min: row.specs?.min, max: row.specs?.max, unit: row.specs?.unit || '' }
    : { identifier: '', name: '', dataType: 'DOUBLE', accessMode: 'r', min: 0, max: 100, unit: '' }
  propDialog.visible = true
}

function savePropDialog() {
  const item = {
    identifier: propDialog.form.identifier.trim(),
    name: propDialog.form.name.trim(),
    dataType: propDialog.form.dataType,
    accessMode: propDialog.form.accessMode,
    specs: { min: propDialog.form.min, max: propDialog.form.max, unit: propDialog.form.unit }
  }
  if (propDialog.editIndex >= 0) tsl.value.properties.splice(propDialog.editIndex, 1, item)
  else tsl.value.properties.push(item)
  propDialog.visible = false
}

function openEventDialog() {
  eventDialog.form = { identifier: '', name: '', level: 'info' }
  eventDialog.visible = true
}

function saveEventDialog() {
  tsl.value.events.push({ ...eventDialog.form, outputParams: [] })
  eventDialog.visible = false
}

function openServiceDialog() {
  serviceDialog.form = { identifier: '', name: '', callType: 'sync' }
  serviceDialog.visible = true
}

function saveServiceDialog() {
  tsl.value.services.push({ ...serviceDialog.form, inputParams: [], outputParams: [] })
  serviceDialog.visible = false
}

function openTriggerDialog(enableLinkage = false) {
  triggerDialog.linkage = enableLinkage
  triggerDialog.form = { name: '', identifier: tsl.value.properties?.[0]?.identifier || '', conditionOp: 'GT', thresholdX: 30, durationMinutes: 0, cooldownSeconds: 60, linkageTargetDeviceId: '', linkageServiceIdentifier: '' }
  triggerDialog.visible = true
}

async function reloadTriggers() {
  const res = await listIotTriggers(productId.value)
  triggers.value = res?.data || []
}

async function submitTrigger() {
  await saveIotTrigger(productId.value, { ...triggerDialog.form, linkageEnabled: triggerDialog.linkage ? 1 : 0 })
  ElMessage.success(tp('触发器已保存'))
  triggerDialog.visible = false
  await reloadTriggers()
}

async function removeTrigger(id) {
  await deleteIotTrigger(productId.value, id)
  triggers.value = triggers.value.filter(item => item.id !== id)
}

async function openAlarmLogsDrawer() {
  alarmDrawer.keyword = ''
  const res = await listIotAlarmLogs(productId.value)
  alarmDrawer.logs = res?.data || []
  alarmDrawer.visible = true
}

function openScheduleDialog() {
  scheduleDialog.form = { name: '', serviceIdentifier: tsl.value.services?.[0]?.identifier || '', commandPayloadJson: '{}', cycleType: 'DAILY', triggerTime: '08:00:00' }
  scheduleDialog.visible = true
}

async function reloadSchedules() {
  const res = await listIotSchedules(productId.value)
  schedules.value = res?.data || []
}

async function submitSchedule() {
  await saveIotSchedule(productId.value, scheduleDialog.form)
  ElMessage.success(tp('定时任务已保存'))
  scheduleDialog.visible = false
  await reloadSchedules()
}

async function removeSchedule(id) {
  await deleteIotSchedule(productId.value, id)
  schedules.value = schedules.value.filter(item => item.id !== id)
}

async function handleRunScheduleNow(row) {
  const res = await runIotScheduleNow(productId.value, row.id)
  const created = Array.isArray(res?.data) ? res.data : []
  ElMessage.success(`${tp('已触发立即执行，生成日志')} ${created.length} ${tp('条')}`)
  await openScheduleLogsDrawer()
}

async function openScheduleLogsDrawer() {
  scheduleLogDrawer.visible = true
  scheduleLogDrawer.loading = true
  try {
    const res = await listIotScheduleLogs(productId.value)
    scheduleLogDrawer.logs = Array.isArray(res?.data) ? res.data : []
  } finally {
    scheduleLogDrawer.loading = false
  }
}

function openWebhookDialog() {
  webhookDialog.name = ''
  webhookDialog.url = ''
  webhookDialog.visible = true
}

async function submitWebhook() {
  await saveIotRoute(productId.value, {
    name: webhookDialog.name,
    routeType: 'API_WEBHOOK',
    configJson: JSON.stringify({ url: webhookDialog.url, method: 'POST' })
  })
  ElMessage.success(tp('转发规则已保存'))
  webhookDialog.visible = false
  const res = await listIotRoutes(productId.value)
  routes.value = res?.data || []
}

async function openOssRouteDialog() {
  await saveIotRoute(productId.value, {
    name: '默认 OSS 文件归档',
    routeType: 'OSS_FILE',
    configJson: JSON.stringify({ ossConfigKey: 'default', pathSuffix: 'records' })
  })
  ElMessage.success(tp('OSS 文件路由已绑定'))
  const res = await listIotRoutes(productId.value)
  routes.value = res?.data || []
}

async function removeRoute(id) {
  await deleteIotRoute(productId.value, id)
  routes.value = routes.value.filter(item => item.id !== id)
}

function openCodecDialog() {
  codecDialog.mode = 'online'
  codecDialog.form = { name: '', codecType: 'JSONPATH', direction: 'BOTH', scriptContent: '' }
  codecDialog.visible = true
}

function triggerCodecFileUpload() {
  codecFileInputRef.value?.click()
}

function onCodecFileSelected(event) {
  const file = event.target?.files?.[0]
  if (event.target) event.target.value = ''
  if (!file) return
  const lower = file.name.toLowerCase()
  if (lower.endsWith('.so') || lower.endsWith('.dll')) {
    ElMessage.error(tp('安全红线：永久禁止上传 .so / .dll 原生动态库'))
    return
  }
  const reader = new FileReader()
  reader.onload = () => {
    if (typeof reader.result === 'string') {
      codecDialog.form.scriptContent = reader.result
    }
  }
  reader.readAsText(file)
}

async function submitCodec() {
  await saveIotCodec(productId.value, codecDialog.form)
  ElMessage.success(tp('编解码规则已保存'))
  codecDialog.visible = false
  const res = await listIotCodecs(productId.value)
  codecs.value = res?.data || []
}

async function removeCodec(id) {
  await deleteIotCodec(productId.value, id)
  codecs.value = codecs.value.filter(item => item.id !== id)
}

async function runFeedSimulation() {
  try {
    const data = JSON.parse(feedForm.jsonText)
    const res = await simulateIotFeed(productId.value, {
      deviceId: feedForm.deviceId || undefined,
      dryRun: !feedForm.deviceId,
      data
    })
    feedResult.value = res?.data
    ElMessage.success(tp('模拟上报成功'))
  } catch (err) {
    feedResult.value = { error: err?.message || String(err) }
  }
}

async function loadDoc() {
  const res = await getIotIntegrationDoc(productId.value)
  integrationDoc.value = res?.data || null
}

async function submitRestream() {
  await createIotRestream(productId.value, { name: restreamDialog.name, targetRtmpUrl: restreamDialog.url })
  ElMessage.success(tp('转推任务已添加'))
  restreamDialog.visible = false
  const res = await getIotVideoIntegration(productId.value)
  videoIntegration.value = res?.data || null
}

async function removeRestream(taskId) {
  await deleteIotRestream(productId.value, taskId)
  const res = await getIotVideoIntegration(productId.value)
  videoIntegration.value = res?.data || null
}

onMounted(() => {
  void loadAll()
})
</script>

<style scoped>
.dme-topbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
  flex-wrap: wrap;
  gap: 10px;
}

.crumb-link {
  font-size: 14px;
  font-weight: 600;
  color: #475569;
  padding: 0;
}

.crumb-sep {
  color: #94a3b8;
}

.crumb-model-name {
  color: #64748b;
  font-weight: 400;
}

.tab-panel {
  padding-top: 4px;
}

.info-form {
  max-width: 1080px;
}

.field-block {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.meta-row {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.icon-upload-row {
  display: flex;
  align-items: center;
  gap: 14px;
}

.hint-caption {
  font-size: 12px;
  color: #94a3b8;
  line-height: 1.4;
}

.info-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  margin-top: 24px;
  padding-top: 16px;
  border-top: 1px solid #f1f5f9;
}

.trait-bar {
  background: #f8fafc;
  border: 1px solid #eef2f7;
  border-radius: 8px;
  padding: 10px 14px;
  margin-bottom: 16px;
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.trait-label {
  font-weight: 600;
  font-size: 13px;
  color: #334155;
}

.views-subtitle {
  font-size: 12px;
  color: #64748b;
  margin-bottom: 6px;
}

.view-card-top {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 8px;
}

.view-card-title {
  font-size: 14px;
  font-weight: 600;
  margin-bottom: 4px;
}

.view-card-sub {
  font-size: 12px;
  opacity: 0.85;
}

.view-card-sub.muted {
  color: #64748b;
}

.view-card-foot {
  display: flex;
  justify-content: space-between;
  font-size: 12px;
  opacity: 0.85;
}

.view-card-foot.muted {
  color: #94a3b8;
}

.notice-banner {
  background: #f0f6ff;
  border: 1px solid #dbeafe;
  color: #1e40af;
  padding: 10px 14px;
  border-radius: 8px;
  font-size: 13px;
  margin-bottom: 16px;
}

.shadow-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
}

@media (max-width: 1100px) {
  .shadow-grid {
    grid-template-columns: 1fr;
  }
}

.preview-cards {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
}

@media (max-width: 1100px) {
  .preview-cards {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

.preview-card {
  border: 1px solid #eef1f7;
  border-radius: 8px;
  padding: 14px;
  background: #fafbfd;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.pc-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
}

.pc-sub {
  font-size: 12px;
  color: #64748b;
}

.biz-split {
  display: grid;
  grid-template-columns: 185px 1fr;
  gap: 16px;
  align-items: start;
}

.biz-content {
  min-width: 0;
}

.codec-add-tile {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 14px 16px;
  border: 1px dashed #cbd5e1;
  border-radius: 8px;
  color: #475569;
  font-size: 13px;
  cursor: pointer;
  margin-bottom: 12px;
  background: #fbfcfe;
}

.codec-add-tile:hover {
  border-color: #2468f2;
  color: #2468f2;
}

.codec-main {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.codec-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}

.codec-active-badge {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  color: #059669;
  font-size: 13px;
  font-weight: 500;
}

.tag-preview-box {
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 6px;
  padding: 12px 14px;
  margin-bottom: 14px;
  font-size: 13px;
}

.tag-preview-label {
  color: #64748b;
  margin-right: 8px;
}

.tag-palette {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.tag-row {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.tag-row-title {
  width: 90px;
  font-size: 13px;
  color: #64748b;
}

.schedule-box {
  width: 100%;
  background: #f8fafc;
  border: 1px solid #eef2f7;
  border-radius: 8px;
  padding: 12px 14px;
  display: flex;
  align-items: center;
  gap: 14px;
  flex-wrap: wrap;
}

.codec-dropzone {
  width: 100%;
  border: 1px dashed #cbd5e1;
  border-radius: 8px;
  padding: 20px;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  color: #64748b;
  font-size: 12px;
  background: #fbfcfe;
}

.codec-dropzone:hover {
  border-color: #2468f2;
  background: #f5f9ff;
}

.icon-picker-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
}

.icon-preset-item {
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  background: #ffffff;
  padding: 14px 8px;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  font-size: 12px;
  color: #334155;
  cursor: pointer;
}

.icon-preset-item:hover,
.icon-preset-item.is-selected {
  border-color: #2468f2;
  background: #eef4ff;
  color: #2468f2;
}
</style>
