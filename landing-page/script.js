/* =================================================================
 * 智瞳 WardRound AI 落地页交互
 * - 滚动入场动画
 * - Hero 手机 3D 倾斜跟随鼠标
 * - 导航栏滚动时阴影
 * - 平滑滚动到锚点
 * ================================================================= */

(function () {
    'use strict';

    // ============ 1. 滚动入场动画 ============
    function initScrollReveal() {
        const candidates = document.querySelectorAll(
            '.section-head, .feature-card, .update-card, .flow-step, .tech-card, .tech-hl, ' +
            '.screen-card, .user-card, .security-copy, .security-visual, ' +
            '.download-copy, .contact-card, .trust-inner'
        );
        candidates.forEach((el, i) => {
            el.classList.add('reveal');
            // 给同组元素错开延迟
            if (i % 4 === 1) el.classList.add('reveal-delay-1');
            else if (i % 4 === 2) el.classList.add('reveal-delay-2');
            else if (i % 4 === 3) el.classList.add('reveal-delay-3');
        });

        if (!('IntersectionObserver' in window)) {
            candidates.forEach(el => el.classList.add('visible'));
            return;
        }

        const observer = new IntersectionObserver((entries) => {
            entries.forEach(entry => {
                if (entry.isIntersecting) {
                    entry.target.classList.add('visible');
                    observer.unobserve(entry.target);
                }
            });
        }, {
            threshold: 0.12,
            rootMargin: '0px 0px -50px 0px'
        });

        candidates.forEach(el => observer.observe(el));
    }

    // ============ 2. Hero 手机 3D 倾斜跟随 ============
    function initHeroTilt() {
        const hero = document.querySelector('.hero-inner');
        const phone = document.getElementById('heroPhone');
        if (!hero || !phone) return;

        // 仅桌面端启用
        if (window.matchMedia('(max-width: 1024px)').matches) return;

        let rafId = null;
        let targetX = 0, targetY = 0;
        let currentX = 0, currentY = 0;

        hero.addEventListener('mousemove', (e) => {
            const rect = hero.getBoundingClientRect();
            const x = (e.clientX - rect.left) / rect.width - 0.5;
            const y = (e.clientY - rect.top) / rect.height - 0.5;
            targetX = y * -8;   // 上下倾斜
            targetY = x * 12;   // 左右旋转
        });

        hero.addEventListener('mouseleave', () => {
            targetX = 0;
            targetY = 0;
        });

        function animate() {
            // 缓动
            currentX += (targetX - currentX) * 0.1;
            currentY += (targetY - currentY) * 0.1;
            phone.style.transform = `rotateX(${currentX}deg) rotateY(${currentY}deg)`;
            rafId = requestAnimationFrame(animate);
        }
        animate();
    }

    // ============ 3. 导航栏滚动效果 ============
    function initNavScroll() {
        const nav = document.querySelector('.nav');
        if (!nav) return;

        let lastY = 0;
        window.addEventListener('scroll', () => {
            const y = window.scrollY;
            if (y > 20) {
                nav.style.boxShadow = '0 4px 16px rgba(0,0,0,0.08)';
            } else {
                nav.style.boxShadow = 'none';
            }
            lastY = y;
        }, { passive: true });
    }

    // ============ 4. 平滑锚点滚动 ============
    function initSmoothScroll() {
        document.querySelectorAll('a[href^="#"]').forEach(link => {
            link.addEventListener('click', (e) => {
                const href = link.getAttribute('href');
                if (!href || href === '#') return;
                const target = document.querySelector(href);
                if (!target) return;
                e.preventDefault();
                const offset = 70;
                const top = target.getBoundingClientRect().top + window.pageYOffset - offset;
                window.scrollTo({ top, behavior: 'smooth' });
            });
        });
    }

    // ============ 5. 数字滚动计数（hero stats）============
    function initCountUp() {
        const stats = document.querySelectorAll('.stat b');
        if (!stats.length) return;

        const observer = new IntersectionObserver((entries) => {
            entries.forEach(entry => {
                if (!entry.isIntersecting) return;
                const el = entry.target;
                const text = el.textContent.trim();
                // 仅处理纯数字/数字+符号
                const match = text.match(/^(\d+(?:\.\d+)?)(.*)$/);
                if (!match) {
                    observer.unobserve(el);
                    return;
                }
                const target = parseFloat(match[1]);
                const suffix = match[2];
                const duration = 1500;
                const start = performance.now();
                function step(now) {
                    const t = Math.min((now - start) / duration, 1);
                    const eased = 1 - Math.pow(1 - t, 3);
                    el.textContent = (target * eased).toFixed(target % 1 === 0 ? 0 : 1) + suffix;
                    if (t < 1) requestAnimationFrame(step);
                }
                requestAnimationFrame(step);
                observer.unobserve(el);
            });
        }, { threshold: 0.5 });

        stats.forEach(s => observer.observe(s));
    }

    // ============ 6. 流动流程节点激活高亮 ============
    function initFlowHighlight() {
        const steps = document.querySelectorAll('.flow-step');
        if (!steps.length) return;

        const observer = new IntersectionObserver((entries) => {
            entries.forEach(entry => {
                if (entry.isIntersecting) {
                    entry.target.querySelector('.flow-num').style.background = 'var(--primary)';
                    entry.target.querySelector('.flow-num').style.color = 'white';
                    entry.target.querySelector('.flow-num').style.transform = 'translate(-50%, -50%) scale(1.1)';
                } else {
                    entry.target.querySelector('.flow-num').style.background = 'var(--surface)';
                    entry.target.querySelector('.flow-num').style.color = 'var(--primary)';
                    entry.target.querySelector('.flow-num').style.transform = 'translate(-50%, -50%) scale(1)';
                }
            });
        }, { threshold: 0.5 });

        steps.forEach(s => observer.observe(s));
    }

    // ============ 7. 课程作业说明 Modal ============
    function initInfoModal() {
        const modal = document.getElementById('infoModal');
        if (!modal) return;

        function open() {
            modal.classList.add('is-open');
            document.body.classList.add('modal-open');
        }

        function close() {
            modal.classList.remove('is-open');
            document.body.classList.remove('modal-open');
        }

        // 触发按钮
        document.querySelectorAll('.js-info-modal').forEach(btn => {
            btn.addEventListener('click', (e) => {
                e.preventDefault();
                open();
            });
        });

        // 关闭按钮与背景
        modal.querySelectorAll('[data-modal-close]').forEach(el => {
            el.addEventListener('click', close);
        });

        // ESC 关闭
        document.addEventListener('keydown', (e) => {
            if (e.key === 'Escape' && modal.classList.contains('is-open')) {
                close();
            }
        });
    }

    // ============ 8. 9 大界面横轴轮播 ============
    function initScreenCarousel() {
        const carousel = document.getElementById('screenCarousel');
        const track = document.getElementById('screenTrack');
        const dots = document.getElementById('screenDots');
        const prevBtn = carousel ? carousel.querySelector('.carousel-arrow-prev') : null;
        const nextBtn = carousel ? carousel.querySelector('.carousel-arrow-next') : null;
        if (!track) return;

        const cards = Array.from(track.querySelectorAll('.screen-card'));
        const dotEls = dots ? Array.from(dots.querySelectorAll('.carousel-dot')) : [];
        const total = cards.length;
        if (!total) return;

        let currentIndex = 0;
        let isScrolling = false;

        // 计算每张卡片中心相对 track 滚动区左边的偏移
        function cardLeftOffset(index) {
            const card = cards[index];
            const trackRect = track.getBoundingClientRect();
            const cardRect = card.getBoundingClientRect();
            // 让卡片在视口内水平居中
            return track.scrollLeft + (cardRect.left - trackRect.left) - (track.clientWidth - cardRect.width) / 2;
        }

        function scrollToIndex(index, smooth) {
            if (index < 0) index = 0;
            if (index > total - 1) index = total - 1;
            currentIndex = index;
            const left = cardLeftOffset(index);
            track.scrollTo({
                left: Math.max(0, left),
                behavior: smooth ? 'smooth' : 'auto'
            });
        }

        function updateActive(index) {
            currentIndex = index;
            cards.forEach((c, i) => c.classList.toggle('is-active', i === index));
            dotEls.forEach((d, i) => d.classList.toggle('is-active', i === index));
            if (prevBtn) prevBtn.disabled = index === 0;
            if (nextBtn) nextBtn.disabled = index === total - 1;
        }

        // 滚动结束：找出离 track 中心最近的卡片为 active
        function onScrollEnd() {
            if (isScrolling) return;
            const trackCenter = track.scrollLeft + track.clientWidth / 2;
            let nearest = 0;
            let nearestDist = Infinity;
            cards.forEach((card, i) => {
                const center = card.offsetLeft + card.offsetWidth / 2;
                const dist = Math.abs(center - trackCenter);
                if (dist < nearestDist) {
                    nearestDist = dist;
                    nearest = i;
                }
            });
            updateActive(nearest);
        }

        let scrollTimer = null;
        track.addEventListener('scroll', () => {
            if (scrollTimer) clearTimeout(scrollTimer);
            scrollTimer = setTimeout(onScrollEnd, 80);
        });

        // 点击卡片：滚动到该位置
        cards.forEach((card, i) => {
            card.addEventListener('click', () => {
                isScrolling = true;
                scrollToIndex(i, true);
                setTimeout(() => { isScrolling = false; onScrollEnd(); }, 500);
            });
        });

        // 左右箭头
        if (prevBtn) prevBtn.addEventListener('click', () => {
            isScrolling = true;
            scrollToIndex(currentIndex - 1, true);
            setTimeout(() => { isScrolling = false; onScrollEnd(); }, 500);
        });
        if (nextBtn) nextBtn.addEventListener('click', () => {
            isScrolling = true;
            scrollToIndex(currentIndex + 1, true);
            setTimeout(() => { isScrolling = false; onScrollEnd(); }, 500);
        });

        // 点击小圆点
        dotEls.forEach((dot, i) => {
            dot.addEventListener('click', () => {
                isScrolling = true;
                scrollToIndex(i, true);
                setTimeout(() => { isScrolling = false; onScrollEnd(); }, 500);
            });
        });

        // 键盘左右键（仅在轮播可见时）
        document.addEventListener('keydown', (e) => {
            if (!carousel) return;
            const rect = carousel.getBoundingClientRect();
            const visible = rect.top < window.innerHeight && rect.bottom > 0;
            if (!visible) return;
            if (e.key === 'ArrowLeft') {
                isScrolling = true;
                scrollToIndex(currentIndex - 1, true);
                setTimeout(() => { isScrolling = false; onScrollEnd(); }, 500);
            } else if (e.key === 'ArrowRight') {
                isScrolling = true;
                scrollToIndex(currentIndex + 1, true);
                setTimeout(() => { isScrolling = false; onScrollEnd(); }, 500);
            }
        });

        // 触摸拖动时不让点击触发
        let touchStartX = 0;
        let touchMoved = false;
        track.addEventListener('touchstart', (e) => {
            touchStartX = e.touches[0].clientX;
            touchMoved = false;
        }, { passive: true });
        track.addEventListener('touchmove', () => {
            touchMoved = true;
        }, { passive: true });
        cards.forEach((card) => {
            card.addEventListener('click', (e) => {
                if (touchMoved) { e.preventDefault(); e.stopPropagation(); }
            }, true);
        });

        // 窗口尺寸变化时重算位置
        let resizeTimer = null;
        window.addEventListener('resize', () => {
            if (resizeTimer) clearTimeout(resizeTimer);
            resizeTimer = setTimeout(() => scrollToIndex(currentIndex, false), 100);
        });

        // 初始：第一张为 active
        updateActive(0);
    }

    // ============ 启动 ============
    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', init);
    } else {
        init();
    }

    function init() {
        initScrollReveal();
        initHeroTilt();
        initNavScroll();
        initSmoothScroll();
        initCountUp();
        initFlowHighlight();
        initInfoModal();
        initScreenCarousel();
    }
})();
