/**
 * WardRound AI 文档查看器
 * 通过 URL hash 切换不同文档：#developer / #changelog
 * 使用 marked.js 解析 Markdown，应用自定义表格/代码块样式
 */
(function () {
    'use strict';

    // ======================== 文档注册表 ========================
    const DOCS = {
        developer: {
            title: '开发者文档',
            icon: '\u{1F4D6}',
            file: 'DEVELOPER.md',
            sub: 'DEVELOPER.md'
        },
        changelog: {
            title: '更新日志',
            icon: '\u{1F4CB}',
            file: 'CHANGELOG.md',
            sub: 'CHANGELOG.md'
        }
    };

    // ======================== marked.js 配置 ========================
    if (window.marked) {
        const renderer = new window.marked.Renderer();
        // 给标题加 id 便于锚点
        const origHeading = renderer.heading.bind(renderer);
        renderer.heading = function (text, level, raw) {
            const id = String(raw || text)
                .toLowerCase()
                .replace(/[^a-z0-9\u4e00-\u9fa5]+/g, '-')
                .replace(/^-+|-+$/g, '');
            return `<h${level} id="${id}">${text}</h${level}>`;
        };
        window.marked.setOptions({
            renderer,
            gfm: true,
            breaks: false,
            smartLists: true
        });
    }

    // ======================== 状态 ========================
    const content = document.getElementById('docContent');
    const sidebar = document.getElementById('docSidebar');
    const docTag = document.getElementById('docTag');

    function currentKey() {
        const hash = (location.hash || '#developer').replace('#', '').toLowerCase();
        return DOCS[hash] ? hash : 'developer';
    }

    function buildSidebar(activeKey) {
        sidebar.innerHTML = `
            <div class="docs-sidebar-section">
                <div class="docs-sidebar-title">项目资料</div>
                ${Object.entries(DOCS).map(([key, d]) => `
                    <a href="#${key}" class="docs-sidebar-item ${key === activeKey ? 'is-active' : ''}">
                        <span class="docs-sidebar-item-icon">${d.icon}</span>
                        <span>${d.title}</span>
                    </a>
                `).join('')}
            </div>
            <div class="docs-sidebar-section">
                <div class="docs-sidebar-title">返回</div>
                <a href="../index.html" class="docs-sidebar-item">
                    <span class="docs-sidebar-item-icon">\u2190</span>
                    <span>回到落地页</span>
                </a>
                <a href="../index.html#about" class="docs-sidebar-item">
                    <span class="docs-sidebar-item-icon">\u{1F465}</span>
                    <span>关于本项目</span>
                </a>
            </div>
        `;
    }

    async function loadDoc(key) {
        const doc = DOCS[key];
        if (!doc) return;

        // 更新侧边栏高亮
        sidebar.querySelectorAll('.docs-sidebar-item').forEach(el => el.classList.remove('is-active'));
        const active = sidebar.querySelector(`a[href="#${key}"]`);
        if (active) active.classList.add('is-active');

        // 更新顶部 tag
        docTag.textContent = doc.sub;

        // 显示加载
        content.innerHTML = '<div class="docs-loading">正在加载 ' + doc.sub + ' ...</div>';

        try {
            const res = await fetch(doc.file, { cache: 'no-cache' });
            if (!res.ok) {
                throw new Error('HTTP ' + res.status);
            }
            const md = await res.text();
            const html = window.marked.parse(md);
            content.innerHTML = html;
            // 滚动到顶部
            window.scrollTo({ top: 0, behavior: 'instant' });
        } catch (err) {
            content.innerHTML = `
                <div class="docs-error">
                    <h3>无法加载 ${doc.sub}</h3>
                    <p>${err.message} · 请通过本地服务器访问（如 http://localhost:8765/docs/viewer.html）</p>
                    <p style="margin-top:12px"><a href="../index.html">← 返回落地页</a></p>
                </div>
            `;
        }
    }

    // ======================== 启动 ========================
    function init() {
        buildSidebar(currentKey());
        loadDoc(currentKey());
    }

    window.addEventListener('hashchange', () => {
        loadDoc(currentKey());
    });

    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', init);
    } else {
        init();
    }
})();
