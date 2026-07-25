/**
 * 写实风格水母渲染
 * 基于真实水母形态：半透明伞盖 + 褶皱触手 + 发光效果
 * 配色方案：#f5faff, #a8bcf6, #8697e4, #5283da, #243b87
 */

(function() {
    'use strict';

    const CONFIG = {
        jellyfishCount: 5,
        animation: {
            floatSpeed: 0.0008,
            floatAmp: 4,
            pulseSpeed: 0.002,
            tentacleWaveSpeed: 0.04,
            breathSpeed: 0.001
        }
    };

    const COLORS = {
        white: '#f5faff',
        lightBlue: '#a8bcf6',
        mediumBlue: '#8697e4',
        deepBlue: '#5283da',
        darkBlue: '#243b87'
    };

    let canvas, ctx;
    let jellyfishes = [];
    let animationId = null;
    let mouseX = -1000, mouseY = -1000;

    /**
     * 水母类 - 写实风格
     */
    class Jellyfish {
        constructor(canvas, index) {
            this.canvas = canvas;
            this.index = index;
            
            // 位置 - 更分散的分布
            this.x = Math.random() * canvas.width * 0.8 + canvas.width * 0.1;
            this.y = Math.random() * canvas.height * 0.5 + canvas.height * 0.1;
            
            // 大小 - 差异更大
            this.scale = 0.7 + Math.random() * 0.5;
            this.bellWidth = 80 * this.scale;
            this.bellHeight = 50 * this.scale;
            
            // 运动
            this.baseX = this.x;
            this.baseY = this.y;
            this.timeOffset = Math.random() * Math.PI * 2;
            
            // 触手 - 更像真实水母
            this.tentacleGroups = {
                // 主触手（长，波浪状）
                primary: [],
                // 次级触手（中等长度）
                secondary: [],
                // 细触须（短而密集）
                oral: []
            };
            
            // 初始化触手
            this.initTentacles();
            
            // 透明度呼吸
            this.breathPhase = Math.random() * Math.PI * 2;
            this.baseAlpha = 0.7 + Math.random() * 0.2;
            
            // 颜色倾向
            this.colorTint = Math.random();
        }

        initTentacles() {
            // 主触手 - 8 条，长而飘逸
            for (let i = 0; i < 8; i++) {
                const angle = (i / 8) * Math.PI - Math.PI / 2;
                this.tentacleGroups.primary.push({
                    baseX: Math.cos(angle) * this.bellWidth * 0.7,
                    baseY: this.bellHeight * 0.6,
                    length: 180 + Math.random() * 60,
                    thickness: 3 + Math.random() * 2,
                    segments: 30,
                    wavePhase: Math.random() * Math.PI * 2,
                    waveAmp: 8 + Math.random() * 4,
                    waveFreq: 0.03 + Math.random() * 0.02,
                    curlDirection: Math.random() > 0.5 ? 1 : -1
                });
            }
            
            // 次级触手 - 12 条，中等长度
            for (let i = 0; i < 12; i++) {
                const angle = (i / 12) * Math.PI - Math.PI / 2;
                this.tentacleGroups.secondary.push({
                    baseX: Math.cos(angle) * this.bellWidth * 0.85,
                    baseY: this.bellHeight * 0.8,
                    length: 120 + Math.random() * 40,
                    thickness: 2 + Math.random() * 1.5,
                    segments: 25,
                    wavePhase: Math.random() * Math.PI * 2,
                    waveAmp: 6 + Math.random() * 3,
                    waveFreq: 0.04 + Math.random() * 0.02
                });
            }
            
            // 口腕触须 - 20 条，短而密集
            for (let i = 0; i < 20; i++) {
                const spread = (i / 20) * Math.PI - Math.PI / 2;
                this.tentacleGroups.oral.push({
                    baseX: (Math.random() - 0.5) * this.bellWidth * 1.2,
                    baseY: this.bellHeight * 0.9,
                    length: 60 + Math.random() * 40,
                    thickness: 1 + Math.random(),
                    segments: 15,
                    wavePhase: Math.random() * Math.PI * 2,
                    waveAmp: 4 + Math.random() * 2,
                    waveFreq: 0.05 + Math.random() * 0.02
                });
            }
        }

        update(time) {
            // 呼吸效果
            this.breathPhase += CONFIG.animation.breathSpeed;
            this.currentAlpha = Math.max(0.6, Math.min(1, 
                this.baseAlpha + Math.sin(this.breathPhase) * 0.15));
            
            // 浮动
            const floatY = Math.sin(time * CONFIG.animation.floatSpeed + this.timeOffset) * CONFIG.animation.floatAmp;
            const floatX = Math.cos(time * CONFIG.animation.floatSpeed * 0.5 + this.timeOffset) * 2;
            this.y = this.baseY + floatY;
            this.x = this.baseX + floatX;
            
            // 鼠标交互
            this.handleInteraction();
        }

        handleInteraction() {
            const dx = mouseX - this.x;
            const dy = mouseY - this.y;
            const dist = Math.sqrt(dx * dx + dy * dy);
            
            if (dist < 150) {
                const angle = Math.atan2(dy, dx);
                const force = (150 - dist) / 150 * 0.5;
                this.baseX = this.x - Math.cos(angle) * force * 30;
                this.baseY = this.y - Math.sin(angle) * force * 30;
            } else {
                // 缓慢恢复
                this.baseX += (this.x - this.baseX) * 0.02;
                this.baseY += (this.y - this.baseY) * 0.02;
            }
        }

        draw(ctx, time) {
            ctx.save();
            ctx.globalAlpha = this.currentAlpha;
            
            // 1. 绘制光晕
            this.drawGlow(ctx);
            
            // 2. 绘制伞盖
            this.drawBell(ctx, time);
            
            // 3. 绘制触手（从后到前）
            this.drawTentacles(ctx, time);
            
            ctx.restore();
        }

        drawGlow(ctx) {
            const glowRadius = Math.max(this.bellWidth, this.bellHeight) * 2;
            
            const gradient = ctx.createRadialGradient(
                this.x, this.y, 0,
                this.x, this.y, glowRadius
            );
            
            gradient.addColorStop(0, 'rgba(245, 250, 255, 0.12)');
            gradient.addColorStop(0.4, 'rgba(168, 188, 246, 0.06)');
            gradient.addColorStop(1, 'rgba(168, 188, 246, 0)');
            
            ctx.fillStyle = gradient;
            ctx.beginPath();
            ctx.arc(this.x, this.y, glowRadius, 0, Math.PI * 2);
            ctx.fill();
        }

        drawBell(ctx, time) {
            ctx.save();
            
            // 伞盖脉动
            const pulse = 1 + Math.sin(time * CONFIG.animation.pulseSpeed) * 0.03;
            
            // 外层光晕
            ctx.shadowBlur = 40;
            ctx.shadowColor = 'rgba(245, 250, 255, 0.6)';
            
            // 半透明渐变 - 模拟真实水母的透明感
            const bellGradient = ctx.createRadialGradient(
                this.x, this.y - this.bellHeight * 0.3, 0,
                this.x, this.y, this.bellWidth * pulse
            );
            
            // 根据颜色倾向调整
            if (this.colorTint < 0.33) {
                bellGradient.addColorStop(0, 'rgba(245, 250, 255, 0.85)');
                bellGradient.addColorStop(0.3, 'rgba(245, 250, 255, 0.6)');
                bellGradient.addColorStop(0.7, 'rgba(168, 188, 246, 0.35)');
                bellGradient.addColorStop(1, 'rgba(134, 151, 228, 0.15)');
            } else if (this.colorTint < 0.66) {
                bellGradient.addColorStop(0, 'rgba(245, 250, 255, 0.8)');
                bellGradient.addColorStop(0.4, 'rgba(168, 188, 246, 0.55)');
                bellGradient.addColorStop(0.8, 'rgba(134, 151, 228, 0.3)');
                bellGradient.addColorStop(1, 'rgba(82, 131, 218, 0.1)');
            } else {
                bellGradient.addColorStop(0, '#ffffff');
                bellGradient.addColorStop(0.3, 'rgba(245, 250, 255, 0.65)');
                bellGradient.addColorStop(0.6, 'rgba(168, 188, 246, 0.4)');
                bellGradient.addColorStop(1, 'rgba(134, 151, 228, 0.2)');
            }
            
            // 绘制伞盖 - 更扁平的半球形
            ctx.beginPath();
            ctx.ellipse(
                this.x, this.y,
                this.bellWidth * pulse,
                this.bellHeight * pulse * 0.7,
                0, Math.PI, 0
            );
            ctx.closePath();
            ctx.fillStyle = bellGradient;
            ctx.fill();
            
            // 伞盖内部纹理 - 放射状脉络
            this.drawBellVeins(ctx, time, pulse);
            
            // 伞盖边缘高光
            this.drawBellRim(ctx, time, pulse);
            
            ctx.restore();
        }

        drawBellVeins(ctx, time, pulse) {
            ctx.save();
            ctx.globalAlpha = 0.25;
            
            const veinCount = 16;
            for (let i = 0; i < veinCount; i++) {
                const angle = Math.PI + (i / (veinCount - 1)) * Math.PI;
                const length = this.bellWidth * 0.85 * pulse;
                
                ctx.beginPath();
                ctx.moveTo(this.x, this.y);
                
                // 曲线脉络
                const controlX = this.x + Math.cos(angle) * length * 0.5 + 
                                Math.sin(time * 0.001 + i) * 3;
                const controlY = this.y + Math.sin(angle) * length * 0.5;
                const endX = this.x + Math.cos(angle) * length;
                const endY = this.y + Math.sin(angle) * length * 0.6;
                
                ctx.quadraticCurveTo(controlX, controlY, endX, endY);
                ctx.strokeStyle = COLORS.white;
                ctx.lineWidth = 1.5;
                ctx.stroke();
            }
            
            // 同心环状纹理
            for (let r = 0.4; r < 0.9; r += 0.25) {
                ctx.beginPath();
                ctx.ellipse(
                    this.x, this.y,
                    this.bellWidth * r * pulse,
                    this.bellHeight * r * pulse * 0.7,
                    0, Math.PI, 0
                );
                ctx.strokeStyle = `rgba(245, 250, 255, 0.2)`;
                ctx.lineWidth = 1;
                ctx.stroke();
            }
            
            ctx.restore();
        }

        drawBellRim(ctx, time, pulse) {
            ctx.save();
            
            // 伞盖边缘的亮边
            ctx.beginPath();
            ctx.ellipse(
                this.x, this.y,
                this.bellWidth * pulse,
                this.bellHeight * pulse * 0.7,
                0, Math.PI, 0
            );
            
            ctx.strokeStyle = 'rgba(245, 250, 255, 0.5)';
            ctx.lineWidth = 2;
            ctx.stroke();
            
            // 内圈光晕
            const innerGlow = ctx.createRadialGradient(
                this.x, this.y - this.bellHeight * 0.2, 0,
                this.x, this.y, this.bellWidth * 0.9
            );
            innerGlow.addColorStop(0, 'rgba(245, 250, 255, 0.3)');
            innerGlow.addColorStop(1, 'rgba(245, 250, 255, 0)');
            
            ctx.fillStyle = innerGlow;
            ctx.fill();
            
            ctx.restore();
        }

        drawTentacles(ctx, time) {
            // 绘制顺序：口腕 -> 次级 -> 主触手
            this.tentacleGroups.oral.forEach(t => this.drawTentacle(ctx, t, time, true));
            this.tentacleGroups.secondary.forEach(t => this.drawTentacle(ctx, t, time, false));
            this.tentacleGroups.primary.forEach(t => this.drawTentacle(ctx, t, time, false));
        }

        drawTentacle(ctx, tentacle, time, isOral) {
            const startX = this.x + tentacle.baseX;
            const startY = this.y + tentacle.baseY;
            
            ctx.save();
            
            // 渐变 - 从上到下由亮到暗
            const gradient = ctx.createLinearGradient(
                startX, startY,
                startX, startY + tentacle.length
            );
            
            if (isOral) {
                // 口腕更透明
                gradient.addColorStop(0, 'rgba(245, 250, 255, 0.5)');
                gradient.addColorStop(0.5, 'rgba(168, 188, 246, 0.3)');
                gradient.addColorStop(1, 'rgba(134, 151, 228, 0.15)');
            } else {
                gradient.addColorStop(0, 'rgba(245, 250, 255, 0.6)');
                gradient.addColorStop(0.3, 'rgba(168, 188, 246, 0.45)');
                gradient.addColorStop(0.6, 'rgba(134, 151, 228, 0.3)');
                gradient.addColorStop(1, 'rgba(82, 131, 218, 0.15)');
            }
            
            ctx.strokeStyle = gradient;
            ctx.lineCap = 'round';
            
            // 绘制波浪形触手
            this.drawWavyTentacle(ctx, tentacle, startX, startY, time);
            
            ctx.restore();
        }

        drawWavyTentacle(ctx, tentacle, startX, startY, time) {
            const { segments, length, thickness, wavePhase, waveAmp, waveFreq } = tentacle;
            const segmentLength = length / segments;
            
            ctx.beginPath();
            ctx.moveTo(startX, startY);
            
            let currentX = startX;
            let currentY = startY;
            
            // 绘制分段曲线，模拟真实触手的波浪形态
            for (let i = 0; i < segments; i++) {
                const progress = i / segments;
                
                // 复合波浪 - 多个正弦波叠加
                const wave1 = Math.sin(progress * Math.PI * 4 + wavePhase + time * waveFreq) * waveAmp;
                const wave2 = Math.sin(progress * Math.PI * 8 + wavePhase * 2 + time * waveFreq * 1.5) * (waveAmp * 0.3);
                const wave3 = Math.sin(progress * Math.PI * 2 + time * waveFreq * 0.5) * (waveAmp * 0.5);
                
                const waveOffset = (wave1 + wave2 + wave3) * (1 - progress * 0.4);
                
                // 触手逐渐变细
                const currentThickness = thickness * (1 - progress * 0.7);
                
                // 控制点
                const nextY = currentY + segmentLength;
                const nextX = startX + waveOffset;
                
                const cpX = currentX + (nextX - currentX) * 0.5;
                const cpY = currentY + segmentLength * 0.5;
                
                ctx.quadraticCurveTo(cpX + waveOffset * 0.3, cpY, nextX, nextY);
                
                currentX = nextX;
                currentY = nextY;
            }
            
            ctx.lineWidth = thickness;
            ctx.stroke();
            
            // 绘制褶皱细节（模拟真实触手的波浪边缘）
            this.drawTentacleRuffles(ctx, tentacle, startX, startY, time);
        }

        drawTentacleRuffles(ctx, tentacle, startX, startY, time) {
            const { segments, length, thickness } = tentacle;
            const segmentLength = length / segments;
            
            ctx.save();
            ctx.globalAlpha = 0.15;
            
            let currentY = startY;
            
            // 在触手两侧绘制波浪状褶皱
            for (let i = 0; i < segments; i += 2) {
                const progress = i / segments;
                const ruffleSize = thickness * (1 - progress * 0.5) * 2;
                
                // 左侧褶皱
                ctx.beginPath();
                ctx.moveTo(startX, currentY);
                ctx.quadraticCurveTo(
                    startX - ruffleSize, currentY + ruffleSize,
                    startX, currentY + ruffleSize * 2
                );
                ctx.strokeStyle = 'rgba(245, 250, 255, 0.3)';
                ctx.lineWidth = 0.5;
                ctx.stroke();
                
                // 右侧褶皱
                ctx.beginPath();
                ctx.moveTo(startX, currentY);
                ctx.quadraticCurveTo(
                    startX + ruffleSize, currentY + ruffleSize,
                    startX, currentY + ruffleSize * 2
                );
                ctx.stroke();
                
                currentY += segmentLength * 2;
            }
            
            ctx.restore();
        }
    }

    /**
     * 动画循环
     */
    function animate(time) {
        ctx.clearRect(0, 0, canvas.width, canvas.height);
        
        // 背景渐变
        drawBackground();
        
        // 更新绘制所有水母
        jellyfishes.forEach(j => {
            j.update(time);
            j.draw(ctx, time);
        });
        
        animationId = requestAnimationFrame(animate);
    }

    /**
     * 背景
     */
    function drawBackground() {
        const width = canvas.width / window.devicePixelRatio;
        const height = canvas.height / window.devicePixelRatio;
        
        const gradient = ctx.createRadialGradient(
            width * 0.3, height * 0.2, 0,
            width * 0.3, height * 0.2, width * 0.9
        );
        gradient.addColorStop(0, 'rgba(36, 59, 135, 0.08)');
        gradient.addColorStop(1, 'rgba(10, 10, 26, 0)');
        
        ctx.fillStyle = gradient;
        ctx.fillRect(0, 0, width, height);
    }

    /**
     * 初始化
     */
    function init() {
        canvas = document.getElementById('jellyfishCanvas');
        if (!canvas) return;
        
        ctx = canvas.getContext('2d');
        
        canvas.style.position = 'fixed';
        canvas.style.top = '0';
        canvas.style.left = '0';
        canvas.style.width = '100%';
        canvas.style.height = '100%';
        canvas.style.backgroundColor = '#0a0a1a';
        canvas.style.zIndex = '0';
        canvas.style.pointerEvents = 'auto';
        
        function resize() {
            const rect = canvas.getBoundingClientRect();
            canvas.width = rect.width * window.devicePixelRatio;
            canvas.height = rect.height * window.devicePixelRatio;
            ctx.scale(window.devicePixelRatio, window.devicePixelRatio);
        }
        
        resize();
        window.addEventListener('resize', resize);
        
        canvas.addEventListener('mousemove', (e) => {
            const rect = canvas.getBoundingClientRect();
            mouseX = (e.clientX - rect.left) * window.devicePixelRatio;
            mouseY = (e.clientY - rect.top) * window.devicePixelRatio;
        });
        
        canvas.addEventListener('mouseleave', () => {
            mouseX = -1000;
            mouseY = -1000;
        });
        
        // 创建水母
        for (let i = 0; i < CONFIG.jellyfishCount; i++) {
            jellyfishes.push(new Jellyfish(canvas, i));
        }
        
        console.log('✓ 写实风格水母已启动');
        animate(0);
    }

    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', init);
    } else {
        init();
    }
})();
