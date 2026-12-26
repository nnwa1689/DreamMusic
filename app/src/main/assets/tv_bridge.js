(function () {
    'use strict';

    if (window.__tvBridgeLoaded) {
        return;
    }
    window.__tvBridgeLoaded = true;

    // -------------------------------------------------------------------------
    // 1. Focus Ring & Virtual Cursor Styles
    // -------------------------------------------------------------------------
    const STYLE_ID = '__apple_music_tv_styles';
    if (!document.getElementById(STYLE_ID)) {
        const style = document.createElement('style');
        style.id = STYLE_ID;
        style.textContent = `
            .__tv-focused {
                outline: 3px solid #FA243C !important;
                outline-offset: 2px !important;
                box-shadow: 0 0 18px rgba(250, 36, 60, 0.75) !important;
                border-radius: 8px !important;
                transition: outline 0.12s ease, box-shadow 0.12s ease !important;
            }
            #__tv-virtual-cursor {
                position: fixed;
                width: 22px;
                height: 22px;
                border-radius: 50%;
                background: rgba(250, 36, 60, 0.9);
                border: 3px solid #FFFFFF;
                box-shadow: 0 2px 10px rgba(0, 0, 0, 0.65);
                pointer-events: none;
                z-index: 2147483647;
                transform: translate(-50%, -50%);
                display: none;
            }
            #__tv-virtual-cursor.clicking {
                transform: translate(-50%, -50%) scale(0.8);
                background: #FFFFFF;
                border-color: #FA243C;
            }
        `;
        (document.head || document.documentElement).appendChild(style);
    }

    // -------------------------------------------------------------------------
    // 2. Shadow-DOM-Aware Helpers
    // -------------------------------------------------------------------------
    const FOCUSABLE_SELECTOR = [
        'a[href]',
        'button:not([disabled])',
        'input:not([disabled]):not([type="hidden"])',
        'textarea:not([disabled])',
        'select:not([disabled])',
        '[role="button"]',
        '[role="link"]',
        '[role="tab"]',
        '[role="menuitem"]',
        '[role="option"]',
        '[tabindex]:not([tabindex="-1"])'
    ].join(',');

    function collectFocusableElements(root, result) {
        if (!root) return;
        const nodes = root.querySelectorAll ? root.querySelectorAll('*') : [];
        for (let i = 0; i < nodes.length; i++) {
            const el = nodes[i];
            if (el.matches && el.matches(FOCUSABLE_SELECTOR)) {
                if (isVisible(el)) {
                    result.push(el);
                }
            }
            if (el.shadowRoot) {
                collectFocusableElements(el.shadowRoot, result);
            }
        }
    }

    function isVisible(el) {
        const rect = el.getBoundingClientRect();
        if (rect.width < 4 || rect.height < 4) return false;
        const style = window.getComputedStyle(el);
        if (style.visibility === 'hidden' || style.display === 'none' || parseFloat(style.opacity) === 0) {
            return false;
        }
        return true;
    }

    function deepElementFromPoint(x, y) {
        let el = document.elementFromPoint(x, y);
        while (el && el.shadowRoot) {
            const nested = el.shadowRoot.elementFromPoint(x, y);
            if (!nested || nested === el) break;
            el = nested;
        }
        return el;
    }

    function isTextInput(el) {
        if (!el) return false;
        const tag = (el.tagName || '').toUpperCase();
        if (tag === 'TEXTAREA') return true;
        if (tag === 'INPUT') {
            const type = (el.type || 'text').toLowerCase();
            return !['button', 'submit', 'checkbox', 'radio', 'range'].includes(type);
        }
        return Boolean(el.isContentEditable);
    }

    // -------------------------------------------------------------------------
    // 3. Spatial Navigation (D-pad Focus Engine)
    // -------------------------------------------------------------------------
    let currentFocused = null;

    function setFocus(el) {
        if (currentFocused && currentFocused !== el) {
            try {
                currentFocused.classList.remove('__tv-focused');
            } catch (_) {}
        }
        currentFocused = el;
        if (el) {
            try {
                el.classList.add('__tv-focused');
                el.scrollIntoView({ behavior: 'smooth', block: 'center', inline: 'center' });
            } catch (_) {}
        }
    }

    function navigate(direction) {
        const elements = [];
        collectFocusableElements(document, elements);
        if (elements.length === 0) return false;

        if (!currentFocused || !document.contains(currentFocused) && !elements.includes(currentFocused)) {
            setFocus(elements[0]);
            return true;
        }

        const curRect = currentFocused.getBoundingClientRect();
        const cx = curRect.left + curRect.width / 2;
        const cy = curRect.top + curRect.height / 2;

        let best = null;
        let bestScore = Infinity;

        for (let i = 0; i < elements.length; i++) {
            const cand = elements[i];
            if (cand === currentFocused) continue;
            const r = cand.getBoundingClientRect();
            const tx = r.left + r.width / 2;
            const ty = r.top + r.height / 2;
            const dx = tx - cx;
            const dy = ty - cy;

            let primary = 0;
            let secondary = 0;

            if (direction === 'right') {
                if (dx <= 6) continue;
                primary = dx;
                secondary = Math.abs(dy);
            } else if (direction === 'left') {
                if (dx >= -6) continue;
                primary = -dx;
                secondary = Math.abs(dy);
            } else if (direction === 'down') {
                if (dy <= 6) continue;
                primary = dy;
                secondary = Math.abs(dx);
            } else if (direction === 'up') {
                if (dy >= -6) continue;
                primary = -dy;
                secondary = Math.abs(dx);
            } else {
                return false;
            }

            // Favor elements well-aligned with the movement axis
            const score = primary + secondary * 2.5;
            if (score < bestScore) {
                bestScore = score;
                best = cand;
            }
        }

        if (best) {
            setFocus(best);
            return true;
        }

        // Scroll page slightly if no candidate in direction
        const scrollStep = 260;
        if (direction === 'down') window.scrollBy({ top: scrollStep, behavior: 'smooth' });
        if (direction === 'up') window.scrollBy({ top: -scrollStep, behavior: 'smooth' });
        return false;
    }

    function selectCurrent() {
        if (!currentFocused) {
            const elements = [];
            collectFocusableElements(document, elements);
            if (elements.length > 0) setFocus(elements[0]);
            return;
        }
        try {
            currentFocused.focus();
            currentFocused.click();
        } catch (_) {}
    }

    // -------------------------------------------------------------------------
    // 4. Virtual Mouse Cursor Mode (Helpful for Apple ID Sign-In / 2FA)
    // -------------------------------------------------------------------------
    let cursorEnabled = false;
    let cursorX = Math.floor(window.innerWidth / 2);
    let cursorY = Math.floor(window.innerHeight / 2);
    const CURSOR_STEP = 36;

    function getCursorEl() {
        let el = document.getElementById('__tv-virtual-cursor');
        if (!el) {
            el = document.createElement('div');
            el.id = '__tv-virtual-cursor';
            (document.body || document.documentElement).appendChild(el);
        }
        return el;
    }

    function updateCursorPos() {
        cursorX = Math.max(4, Math.min(window.innerWidth - 4, cursorX));
        cursorY = Math.max(4, Math.min(window.innerHeight - 4, cursorY));
        const el = getCursorEl();
        el.style.left = cursorX + 'px';
        el.style.top = cursorY + 'px';
    }

    function setCursorMode(enabled) {
        cursorEnabled = Boolean(enabled);
        const el = getCursorEl();
        el.style.display = cursorEnabled ? 'block' : 'none';
        if (cursorEnabled) {
            updateCursorPos();
        }
    }

    function moveCursor(direction) {
        if (direction === 'left') cursorX -= CURSOR_STEP;
        if (direction === 'right') cursorX += CURSOR_STEP;
        if (direction === 'up') {
            cursorY -= CURSOR_STEP;
            if (cursorY < 60) window.scrollBy({ top: -180, behavior: 'smooth' });
        }
        if (direction === 'down') {
            cursorY += CURSOR_STEP;
            if (cursorY > window.innerHeight - 60) window.scrollBy({ top: 180, behavior: 'smooth' });
        }
        updateCursorPos();

        const target = deepElementFromPoint(cursorX, cursorY);
        if (target) {
            target.dispatchEvent(new MouseEvent('mousemove', {
                bubbles: true, cancelable: true, clientX: cursorX, clientY: cursorY
            }));
        }
    }

    function clickCursor() {
        const el = getCursorEl();
        el.classList.add('clicking');
        setTimeout(() => el.classList.remove('clicking'), 140);

        const target = deepElementFromPoint(cursorX, cursorY);
        if (!target) return;
        const opts = { bubbles: true, cancelable: true, view: window, clientX: cursorX, clientY: cursorY };
        try {
            target.dispatchEvent(new PointerEvent('pointerdown', opts));
            target.dispatchEvent(new MouseEvent('mousedown', opts));
            target.dispatchEvent(new PointerEvent('pointerup', opts));
            target.dispatchEvent(new MouseEvent('mouseup', opts));
            target.dispatchEvent(new MouseEvent('click', opts));
            if (typeof target.focus === 'function') target.focus();
        } catch (_) {}
    }

    // -------------------------------------------------------------------------
    // 5. Apple Music Playback Controls (MusicKit + DOM Fallback)
    // -------------------------------------------------------------------------
    function getMusicKit() {
        try {
            if (window.MusicKit && typeof window.MusicKit.getInstance === 'function') {
                return window.MusicKit.getInstance();
            }
        } catch (_) {}
        return null;
    }

    function findAudioElements() {
        const audios = [];
        function scan(root) {
            if (!root || !root.querySelectorAll) return;
            const list = root.querySelectorAll('audio, video');
            for (let i = 0; i < list.length; i++) audios.push(list[i]);
            const all = root.querySelectorAll('*');
            for (let i = 0; i < all.length; i++) {
                if (all[i].shadowRoot) scan(all[i].shadowRoot);
            }
        }
        scan(document);
        return audios;
    }

    function clickButtonByLabel(keywords) {
        const elements = [];
        collectFocusableElements(document, elements);
        for (let i = 0; i < elements.length; i++) {
            const label = (
                elements[i].getAttribute('aria-label') ||
                elements[i].getAttribute('title') ||
                elements[i].textContent ||
                ''
            ).toLowerCase();
            for (let k = 0; k < keywords.length; k++) {
                if (label.includes(keywords[k])) {
                    elements[i].click();
                    return true;
                }
            }
        }
        return false;
    }

    function play() {
        const mk = getMusicKit();
        if (mk && typeof mk.play === 'function') {
            mk.play().catch(() => {});
            return;
        }
        const audios = findAudioElements();
        if (audios.length > 0) {
            audios.forEach(a => a.play().catch(() => {}));
            return;
        }
        clickButtonByLabel(['play', '播放']);
    }

    function pause() {
        const mk = getMusicKit();
        if (mk && typeof mk.pause === 'function') {
            mk.pause();
            return;
        }
        const audios = findAudioElements();
        if (audios.length > 0) {
            audios.forEach(a => a.pause());
            return;
        }
        clickButtonByLabel(['pause', '暫停']);
    }

    function togglePlayPause() {
        const mk = getMusicKit();
        if (mk) {
            if (mk.isPlaying) {
                mk.pause();
            } else {
                mk.play().catch(() => {});
            }
            return;
        }
        const audios = findAudioElements();
        if (audios.length > 0) {
            const anyPlaying = audios.some(a => !a.paused);
            if (anyPlaying) {
                audios.forEach(a => a.pause());
            } else {
                audios.forEach(a => a.play().catch(() => {}));
            }
            return;
        }
        clickButtonByLabel(['pause', 'play', '暫停', '播放']);
    }

    function next() {
        const mk = getMusicKit();
        if (mk && typeof mk.skipToNextItem === 'function') {
            mk.skipToNextItem().catch(() => {});
            return;
        }
        clickButtonByLabel(['next', '下一首', 'skip forward']);
    }

    function previous() {
        const mk = getMusicKit();
        if (mk && typeof mk.skipToPreviousItem === 'function') {
            mk.skipToPreviousItem().catch(() => {});
            return;
        }
        clickButtonByLabel(['previous', '上一首', 'skip back']);
    }

    function setVolume(vol) {
        const clamped = Math.max(0, Math.min(1, Number(vol)));
        const mk = getMusicKit();
        if (mk && typeof mk.volume !== 'undefined') {
            try { mk.volume = clamped; } catch (_) {}
        }
        findAudioElements().forEach(a => {
            try { a.volume = clamped; } catch (_) {}
        });
    }

    let playRequestSeq = 0;
    let lastPlayRequestAt = 0;
    let reportedEnded = false;
    let hasEverHadItem = false;
    let desiredRepeatMode = 0; // 0 = off, 1 = one, 2 = all
    let desiredShuffleMode = 0; // 0 = off, 1 = songs
    let desiredAutoplay = false;

    function applyPlaybackModes(mk) {
        if (!mk) return;
        try {
            if ('repeatMode' in mk) {
                mk.repeatMode = desiredRepeatMode;
            }
        } catch (_) {}
        try {
            if ('shuffleMode' in mk) {
                mk.shuffleMode = desiredShuffleMode;
            }
        } catch (_) {}
        try {
            if ('autoplayEnabled' in mk) {
                mk.autoplayEnabled = desiredAutoplay;
            }
        } catch (_) {}
    }

    function setRepeatMode(mode) {
        const m = Number(mode);
        desiredRepeatMode = (m === 1 || m === 2) ? m : 0;
        const mk = getMusicKit();
        if (mk) {
            try { mk.repeatMode = desiredRepeatMode; } catch (_) {}
        }
    }

    function setShuffleMode(enabled) {
        desiredShuffleMode = enabled ? 1 : 0;
        const mk = getMusicKit();
        if (mk) {
            try { mk.shuffleMode = desiredShuffleMode; } catch (_) {}
        }
    }

    function setAutoplay(enabled) {
        desiredAutoplay = Boolean(enabled);
        const mk = getMusicKit();
        if (mk) {
            try { mk.autoplayEnabled = desiredAutoplay; } catch (_) {}
        }
    }

    function sleep(ms) {
        return new Promise(resolve => setTimeout(resolve, ms));
    }

    async function ensurePlaying(mk, seq) {
        if (seq !== playRequestSeq) return;
        try {
            await mk.play();
        } catch (err) {
            // MusicKit occasionally throws if still preparing; retry once after a short settle
            await sleep(450);
            if (seq !== playRequestSeq) return;
            if (!mk.isPlaying) {
                try { await mk.play(); } catch (_) {}
            }
        }
        // Second safety check for slow Widevine/HLS handshakes
        await sleep(900);
        if (seq !== playRequestSeq) return;
        if (!mk.isPlaying) {
            try { await mk.play(); } catch (_) {}
        }
    }

    function notifyPlaybackError(message) {
        if (window.AndroidBridge && typeof window.AndroidBridge.onPlaybackError === 'function') {
            window.AndroidBridge.onPlaybackError(String(message || 'ERR_TRACK_UNAVAILABLE'));
        }
    }

    async function playItem(type, id, startIndex) {
        const mk = getMusicKit();
        if (!mk) {
            console.error('[TVBridge] MusicKit not ready for playItem');
            notifyPlaybackError('ERR_ENGINE_NOT_READY');
            return;
        }
        const seq = ++playRequestSeq;
        lastPlayRequestAt = Date.now();
        reportedEnded = false;
        const idx = Number(startIndex) || 0;
        const opts = {};
        if (type === 'playlist') opts.playlist = id;
        else if (type === 'album') opts.album = id;
        else if (type === 'station') opts.station = id;
        else opts.song = id;
        if (idx > 0) opts.startWith = idx;

        try {
            try { await mk.stop(); } catch (_) {}
            if (seq !== playRequestSeq) return;
            await mk.setQueue(opts);
            applyPlaybackModes(mk);
            await ensurePlaying(mk, seq);
        } catch (err) {
            console.error('[TVBridge] playItem failed:', type, id, err && err.message ? err.message : err);
            if (seq !== playRequestSeq) return;
            try {
                await mk.setQueue(Object.assign({}, opts, { startPlaying: true }));
                await sleep(500);
                if (seq === playRequestSeq && !mk.isPlaying) {
                    try { await mk.play(); } catch (_) {}
                }
            } catch (err2) {
                console.error('[TVBridge] playItem fallback failed:', err2 && err2.message ? err2.message : err2);
                notifyPlaybackError('ERR_REGION_UNAVAILABLE');
            }
        }
    }

    async function playSongs(idsJson, startIndex, fallbackType, fallbackCollectionId, fallbackLibId) {
        const mk = getMusicKit();
        if (!mk) {
            console.error('[TVBridge] MusicKit not ready for playSongs');
            notifyPlaybackError('ERR_ENGINE_NOT_READY');
            return;
        }
        let ids = [];
        try {
            ids = JSON.parse(idsJson);
        } catch (_) {}

        const seq = ++playRequestSeq;
        lastPlayRequestAt = Date.now();
        reportedEnded = false;
        const idx = Math.max(0, Number(startIndex) || 0);
        const targetId = (Array.isArray(ids) && ids[idx]) || (Array.isArray(ids) && ids[0]) || '';
        const windowIds = Array.isArray(ids) ? ids.slice(idx, idx + 40).filter(Boolean) : [];

        // Layer 1: If inside a playlist or album, prefer native MusicKit collection queue + startWith
        // This handles region-matched library tracks and iCloud Music Library seamlessly.
        if (fallbackType && fallbackCollectionId) {
            try {
                const opts = {};
                if (fallbackType === 'playlist') opts.playlist = fallbackCollectionId;
                else if (fallbackType === 'album') opts.album = fallbackCollectionId;
                if (idx > 0) opts.startWith = idx;

                try { await mk.stop(); } catch (_) {}
                if (seq !== playRequestSeq) return;
                await mk.setQueue(opts);
                applyPlaybackModes(mk);
                await ensurePlaying(mk, seq);
                return;
            } catch (colErr) {
                console.error('[TVBridge] collection queue failed, falling back to songs:', fallbackType, fallbackCollectionId, colErr && colErr.message ? colErr.message : colErr);
                if (seq !== playRequestSeq) return;
            }
        }

        // Layer 2: Batch catalog songs queue (filter out library-only i.xxx IDs which break { songs: [...] })
        const catalogWindowIds = windowIds.filter(id => id && !String(id).startsWith('i.'));
        if (catalogWindowIds.length > 0 && !String(targetId).startsWith('i.')) {
            try {
                try { await mk.stop(); } catch (_) {}
                if (seq !== playRequestSeq) return;
                await mk.setQueue({ songs: catalogWindowIds, startWith: 0 });
                applyPlaybackModes(mk);
                await ensurePlaying(mk, seq);
                return;
            } catch (err) {
                console.error('[TVBridge] playSongs batch failed:', targetId, err && err.message ? err.message : err);
                if (seq !== playRequestSeq) return;
            }
        }

        // Layer 3: Try library ID (i.xxx) if available
        if (fallbackLibId && fallbackLibId !== targetId) {
            try {
                await mk.setQueue({ song: fallbackLibId });
                await ensurePlaying(mk, seq);
                return;
            } catch (libErr) {
                console.error('[TVBridge] playSongs libraryId failed:', fallbackLibId, libErr && libErr.message ? libErr.message : libErr);
                if (seq !== playRequestSeq) return;
            }
        }

        // Layer 4: Single catalog song fallback
        if (targetId) {
            try {
                await mk.setQueue({ song: targetId });
                await ensurePlaying(mk, seq);
                return;
            } catch (err2) {
                console.error('[TVBridge] playSongs single failed:', targetId, err2 && err2.message ? err2.message : err2);
            }
        }

        notifyPlaybackError('ERR_REGION_UNAVAILABLE');
    }

    function seekTo(seconds) {
        const mk = getMusicKit();
        if (mk && typeof mk.seekToTime === 'function') {
            mk.seekToTime(Number(seconds) || 0).catch(() => {});
        }
    }

    function extractDevTokenFromMeta() {
        try {
            const meta = document.querySelector('meta[name="desktop-music-app/config/environment"]');
            if (!meta) return '';
            const decoded = decodeURIComponent(meta.getAttribute('content') || '');
            const parsed = JSON.parse(decoded);
            return (parsed && parsed.MEDIA_API && parsed.MEDIA_API.token) || '';
        } catch (_) {
            return '';
        }
    }

    function resolveArtworkUrl(item) {
        if (!item) return '';
        let url = '';
        if (item.artworkURL) {
            url = item.artworkURL;
        } else if (item.attributes && item.attributes.artwork && item.attributes.artwork.url) {
            url = item.attributes.artwork.url;
        }
        if (!url && navigator.mediaSession && navigator.mediaSession.metadata && navigator.mediaSession.metadata.artwork) {
            const list = navigator.mediaSession.metadata.artwork;
            if (list.length > 0) url = list[list.length - 1].src || '';
        }
        if (!url) return '';
        return url.replace('{w}', '600').replace('{h}', '600').replace('{f}', 'jpg');
    }

    // -------------------------------------------------------------------------
    // 5b. Auto-Trigger Sign-In Modal for TV First-Time Login
    // -------------------------------------------------------------------------
    let signInTimer = null;

    function findSignInButton() {
        const elements = [];
        collectFocusableElements(document, elements);
        for (let i = 0; i < elements.length; i++) {
            const el = elements[i];
            const testId = (el.getAttribute('data-testid') || '').toLowerCase();
            const cls = (typeof el.className === 'string' ? el.className : '').toLowerCase();
            const aria = (el.getAttribute('aria-label') || '').trim().toLowerCase();
            const text = (el.textContent || '').trim().toLowerCase();

            if (testId.includes('sign-in') || testId.includes('signin')) {
                return el;
            }
            if (
                text === '登入' ||
                text === 'sign in' ||
                text === '登录' ||
                aria === '登入' ||
                aria === 'sign in' ||
                aria === '登录' ||
                (cls.includes('sign-in') && text.length > 0 && text.length <= 12)
            ) {
                return el;
            }
        }
        return null;
    }

    function signOut() {
        try {
            const mk = getMusicKit();
            if (mk) {
                try { mk.stop(); } catch (_) {}
                if (typeof mk.unauthorize === 'function') {
                    mk.unauthorize().catch(() => {});
                }
            }
        } catch (_) {}
        try { localStorage.clear(); } catch (_) {}
        try { sessionStorage.clear(); } catch (_) {}
        lastCredKey = '';
        lastReportKey = '';
        lastAuthVisible = false;
    }

    function getSignInButtonRatio() {
        const btn = findSignInButton();
        if (!btn || !window.innerWidth || !window.innerHeight) return '';
        const rect = btn.getBoundingClientRect();
        if (rect.width < 10 || rect.height < 10) return '';
        const xr = (rect.left + rect.width / 2) / window.innerWidth;
        const yr = (rect.top + rect.height / 2) / window.innerHeight;
        return xr.toFixed(4) + ',' + yr.toFixed(4);
    }

    function triggerSignIn() {
        if (signInTimer) {
            clearInterval(signInTimer);
            signInTimer = null;
        }
        let attempts = 0;
        let lastClickAt = 0;
        let triedAuthorize = false;
        const maxAttempts = 20;

        function tryNow() {
            attempts++;
            const mk = getMusicKit();
            if ((mk && mk.isAuthorized && mk.musicUserToken) || hasVisibleAuthIframe()) {
                checkAuthIframe();
                if (signInTimer) {
                    clearInterval(signInTimer);
                    signInTimer = null;
                }
                return true;
            }

            const now = Date.now();
            const btn = findSignInButton();
            if (btn && now - lastClickAt >= 2800) {
                lastClickAt = now;
                try {
                    const rect = btn.getBoundingClientRect();
                    const cx = rect.left + rect.width / 2;
                    const cy = rect.top + rect.height / 2;
                    const opts = { bubbles: true, cancelable: true, view: window, clientX: cx, clientY: cy };
                    btn.focus();
                    btn.dispatchEvent(new PointerEvent('pointerdown', opts));
                    btn.dispatchEvent(new MouseEvent('mousedown', opts));
                    btn.dispatchEvent(new PointerEvent('pointerup', opts));
                    btn.dispatchEvent(new MouseEvent('mouseup', opts));
                    btn.click();
                } catch (_) {}
                setTimeout(checkAuthIframe, 600);
                setTimeout(checkAuthIframe, 1400);
                return false;
            }

            if (!triedAuthorize && attempts >= 8 && mk && typeof mk.authorize === 'function') {
                triedAuthorize = true;
                try { mk.authorize().catch(() => {}); } catch (_) {}
            }

            if (attempts >= maxAttempts && signInTimer) {
                clearInterval(signInTimer);
                signInTimer = null;
            }
            return false;
        }

        if (!tryNow()) {
            signInTimer = setInterval(tryNow, 500);
        }
    }

    // -------------------------------------------------------------------------
    // 6. Real-Time Playback Metadata Sync & Cross-Origin Auth Iframe Detection
    // -------------------------------------------------------------------------
    let lastReportKey = '';
    let lastCredKey = '';
    let lastAuthVisible = false;

    function hasVisibleAuthIframe() {
        const iframes = [];
        function scanIframes(root) {
            if (!root || !root.querySelectorAll) return;
            const list = root.querySelectorAll('iframe');
            for (let i = 0; i < list.length; i++) iframes.push(list[i]);
            const all = root.querySelectorAll('*');
            for (let i = 0; i < all.length; i++) {
                if (all[i].shadowRoot) scanIframes(all[i].shadowRoot);
            }
        }
        scanIframes(document);

        for (let i = 0; i < iframes.length; i++) {
            const f = iframes[i];
            const r = f.getBoundingClientRect();
            if (r.width < 220 || r.height < 220) continue;
            const style = window.getComputedStyle(f);
            if (style.display === 'none' || style.visibility === 'hidden' || parseFloat(style.opacity) === 0) {
                continue;
            }
            const src = (f.getAttribute('src') || '').toLowerCase();
            const id = (f.id || '').toLowerCase();
            const name = (f.getAttribute('name') || '').toLowerCase();
            if (
                src.includes('idmsa.apple.com') ||
                src.includes('appleid.apple.com') ||
                src.includes('appleauth') ||
                id.includes('aid-auth') ||
                name.includes('aid-auth') ||
                r.width >= 300
            ) {
                return true;
            }
        }
        return false;
    }

    function checkAuthIframe() {
        if (!window.AndroidBridge || typeof window.AndroidBridge.onAuthIframeChanged !== 'function') {
            return;
        }
        const visible = hasVisibleAuthIframe();
        if (visible !== lastAuthVisible) {
            lastAuthVisible = visible;
            window.AndroidBridge.onAuthIframeChanged(visible);
        }
    }

    function reportCredentials() {
        if (!window.AndroidBridge || typeof window.AndroidBridge.onAuthCredentialsUpdated !== 'function') {
            return;
        }
        const mk = getMusicKit();
        const devToken = (mk && (mk.developerToken || (mk.api && mk.api.developerToken))) || extractDevTokenFromMeta() || '';
        const userToken = (mk && mk.musicUserToken) || '';
        const storefront = (mk && (mk.storefrontId || mk.storefrontCountryCode)) || 'us';
        const authorized = Boolean(mk && mk.isAuthorized && userToken);

        const key = `${devToken.slice(0, 16)}|${userToken.slice(0, 16)}|${storefront}|${authorized}`;
        if (devToken && key !== lastCredKey) {
            lastCredKey = key;
            window.AndroidBridge.onAuthCredentialsUpdated(devToken, userToken, storefront, authorized);
        }
    }

    let authCheckTick = 0;
    let lastStallTime = -1;
    let stallTicks = 0;

    function suppressBackgroundVideos() {
        function scanVideos(root) {
            if (!root || !root.querySelectorAll) return;
            const videos = root.querySelectorAll('video');
            for (let i = 0; i < videos.length; i++) {
                const v = videos[i];
                // Apple Music animated album artwork videos are muted/looping; kill them to free HW HEVC decoder
                if (v.muted || v.loop || v.hasAttribute('muted') || v.hasAttribute('loop')) {
                    try {
                        if (!v.paused) v.pause();
                        if (v.currentSrc || v.src) {
                            v.removeAttribute('src');
                            v.srcObject = null;
                            v.load();
                        }
                    } catch (_) {}
                }
            }
            const all = root.querySelectorAll('*');
            for (let i = 0; i < all.length; i++) {
                if (all[i].shadowRoot) scanVideos(all[i].shadowRoot);
            }
        }
        try { scanVideos(document); } catch (_) {}
    }

    function reportPlaybackState() {
        const mk = getMusicKit();
        const isAuth = Boolean(mk && mk.isAuthorized && mk.musicUserToken);

        // Only scan DOM for Apple ID auth iframe when NOT logged in (every ~600ms)
        authCheckTick++;
        if (authCheckTick % 10 === 0) {
            suppressBackgroundVideos();
        }
        if (!isAuth && authCheckTick % 2 === 0) {
            checkAuthIframe();
        } else if (isAuth && lastAuthVisible) {
            lastAuthVisible = false;
            if (window.AndroidBridge && typeof window.AndroidBridge.onAuthIframeChanged === 'function') {
                window.AndroidBridge.onAuthIframeChanged(false);
            }
        }

        if (authCheckTick % 5 === 1 || !lastCredKey) {
            reportCredentials();
        }

        if (!window.AndroidBridge || typeof window.AndroidBridge.onPlaybackStateChanged !== 'function') {
            return;
        }
        let songId = '';
        let title = '';
        let artist = '';
        let album = '';
        let artworkUrl = '';
        let playing = false;
        let currentTime = 0;
        let duration = 0;

        if (mk) {
            playing = Boolean(mk.isPlaying);
            currentTime = Number(mk.currentPlaybackTime) || 0;
            duration = Number(mk.currentPlaybackDuration) || 0;
            const pbState = Number(mk.playbackState);
            const item = mk.nowPlayingItem;

            // Auto-recover if MusicKit stalls mid-song (playing=2, loading=1, or waiting=8 with frozen currentTime)
            if ((pbState === 1 || pbState === 2 || pbState === 8) && item && (duration <= 0 || currentTime < duration - 1.5)) {
                if (Math.abs(currentTime - lastStallTime) < 0.05) {
                    stallTicks++;
                    if (stallTicks === 33) {
                        console.warn('[TVBridge] Mid-song stall (~10s), retrying play()');
                        try { mk.play().catch(() => {}); } catch (_) {}
                    } else if (stallTicks === 53) {
                        console.warn('[TVBridge] Mid-song stall (~16s), nudging HLS buffer via seekToTime + play()');
                        const resumeAt = Math.max(0, currentTime);
                        try {
                            if (typeof mk.seekToTime === 'function') {
                                mk.seekToTime(resumeAt).then(() => mk.play()).catch(() => {});
                            } else {
                                mk.play().catch(() => {});
                            }
                        } catch (_) {}
                    } else if (stallTicks >= 90) {
                        stallTicks = 0;
                    }
                } else {
                    lastStallTime = currentTime;
                    stallTicks = 0;
                }
            } else {
                lastStallTime = currentTime;
                stallTicks = 0;
            }

            // MusicKit states: 4=stopped, 5=ended, 10=completed
            const isQueueFinished = (
                pbState === 10 ||
                pbState === 5 ||
                (pbState === 4 && !item) ||
                (!playing && !item && pbState !== 1 && pbState !== 3)
            );
            const isSwitchingTrack = (Date.now() - lastPlayRequestAt) < 5000;

            if (isQueueFinished && !isSwitchingTrack) {
                // Infinite playlist loop (repeatMode === 2) fallback if MusicKit didn't auto-wrap
                if (desiredRepeatMode === 2 && mk.queue && mk.queue.items && mk.queue.items.length > 0) {
                    lastPlayRequestAt = Date.now();
                    reportedEnded = false;
                    try {
                        mk.repeatMode = 2;
                        if (typeof mk.changeToMediaAtIndex === 'function') {
                            mk.changeToMediaAtIndex(0).then(() => mk.play()).catch(() => {});
                        } else {
                            mk.play().catch(() => {});
                        }
                    } catch (_) {}
                    return;
                }
                if (desiredRepeatMode === 1 && item) {
                    lastPlayRequestAt = Date.now();
                    reportedEnded = false;
                    try {
                        mk.repeatMode = 1;
                        if (typeof mk.seekToTime === 'function') {
                            mk.seekToTime(0).then(() => mk.play()).catch(() => {});
                        } else {
                            mk.play().catch(() => {});
                        }
                    } catch (_) {}
                    return;
                }
                if (!reportedEnded && hasEverHadItem) {
                    reportedEnded = true;
                    lastReportKey = '';
                    if (window.AndroidBridge && typeof window.AndroidBridge.onPlaybackEnded === 'function') {
                        window.AndroidBridge.onPlaybackEnded();
                    }
                }
                return;
            }

            if (item) {
                hasEverHadItem = true;
                reportedEnded = false;
                songId = (
                    (item.attributes && item.attributes.playParams && item.attributes.playParams.catalogId) ||
                    (item.playParams && item.playParams.catalogId) ||
                    item.id ||
                    ''
                );
                title = item.title || (item.attributes && item.attributes.name) || '';
                artist = item.artistName || (item.attributes && item.attributes.artistName) || '';
                album = item.albumName || (item.attributes && item.attributes.albumName) || '';
                artworkUrl = resolveArtworkUrl(item);
            }
        }

        if (!title && navigator.mediaSession && navigator.mediaSession.metadata) {
            const meta = navigator.mediaSession.metadata;
            title = meta.title || '';
            artist = meta.artist || '';
            album = meta.album || '';
            if (!artworkUrl) artworkUrl = resolveArtworkUrl(null);
        }

        if (!playing) {
            const audios = findAudioElements();
            playing = audios.some(a => !a.paused && !a.ended);
        }

        const timeBucket = Math.floor(currentTime * 4);
        const key = `${songId}|${title}|${artist}|${album}|${artworkUrl}|${playing}|${timeBucket}|${Math.floor(duration)}`;
        if (key !== lastReportKey) {
            lastReportKey = key;
            window.AndroidBridge.onPlaybackStateChanged(title, artist, album, playing);
            if (typeof window.AndroidBridge.onPlaybackDetailsUpdated === 'function') {
                window.AndroidBridge.onPlaybackDetailsUpdated(
                    String(songId), title, artist, album, artworkUrl, playing, currentTime, duration
                );
            }
        }
    }

    setInterval(reportPlaybackState, 300);

    // -------------------------------------------------------------------------
    // 7. Public Bridge API for MainActivity / PlaybackService
    // -------------------------------------------------------------------------
    window.__tvBridge = {
        navigate,
        select: selectCurrent,
        setCursorMode,
        moveCursor,
        clickCursor,
        isCursorMode: () => cursorEnabled,
        isEditingText: () => isTextInput(document.activeElement),
        play,
        pause,
        togglePlayPause,
        next,
        previous,
        setVolume,
        playItem,
        playSongs,
        seekTo,
        setRepeatMode,
        setShuffleMode,
        setAutoplay,
        triggerSignIn,
        getSignInButtonRatio,
        signOut,
        refreshCredentials: () => { lastCredKey = ''; reportCredentials(); }
    };
})();
