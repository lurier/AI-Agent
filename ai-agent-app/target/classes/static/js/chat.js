let currentUser = null;
let currentSessionId = null;

document.addEventListener('DOMContentLoaded', function() {
    currentUser = localStorage.getItem('username');
    if (!currentUser) {
        window.location.href = '/login';
        return;
    }
    document.getElementById('user-name').textContent = '👤 ' + currentUser;
    
    initSession();
    
    // 历史对话悬浮显示控制
    const avatarWrapper = document.querySelector('.avatar-wrapper');
    const historySidebar = document.getElementById('history-sidebar');
    
    avatarWrapper.addEventListener('mouseenter', function() {
        historySidebar.style.display = 'block';
    });
    
    historySidebar.addEventListener('mouseenter', function() {
        historySidebar.style.display = 'block';
    });
    
    historySidebar.addEventListener('mouseleave', function() {
        historySidebar.style.display = 'none';
    });
    
    avatarWrapper.addEventListener('mouseleave', function() {
        setTimeout(() => {
            if (!historySidebar.matches(':hover')) {
                historySidebar.style.display = 'none';
            }
        }, 300);
    });
});

async function initSession() {
    try {
        console.log('初始化会话...');
        const response = await fetch('/api/session/latest', {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json'
            },
            body: JSON.stringify({ username: currentUser })
        });
        const data = await response.json();
        console.log('初始化会话响应:', data);
        if (data.success) {
            currentSessionId = data.sessionId;
            console.log('当前会话ID:', currentSessionId);
            await loadMessages(currentSessionId);
            await loadSessionList();
        } else {
            console.error('初始化会话失败:', data.message);
            // 如果失败，创建新会话
            await createNewSession();
        }
    } catch (error) {
        console.error('初始化会话失败:', error);
        // 如果失败，创建新会话
        await createNewSession();
    }
}

async function loadSessionList() {
    try {
        const response = await fetch('/api/session/list', {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json'
            },
            body: JSON.stringify({ username: currentUser })
        });
        const data = await response.json();
        if (data.success) {
            renderSessionList(data.sessions);
        }
    } catch (error) {
        console.error('加载会话列表失败:', error);
    }
}

function renderSessionList(sessions) {
    const sessionList = document.getElementById('session-list');
    sessionList.innerHTML = '';
    
    if (!sessions || sessions.length === 0) {
        sessionList.innerHTML = '<div class="empty-sessions">暂无对话历史</div>';
        return;
    }
    
    sessions.forEach(session => {
        const item = document.createElement('div');
        item.className = 'session-item' + (session.id === currentSessionId ? ' active' : '');
        item.dataset.sessionId = session.id;
        
        item.innerHTML = `
            <div class="session-icon">💬</div>
            <div class="session-info">
                <div class="session-title">${escapeHtml(session.title)}</div>
                <div class="session-time">${formatTime(session.updatedAt)}</div>
            </div>
            <button class="session-delete" onclick="deleteSession(${session.id}); event.stopPropagation();">🗑️</button>
        `;
        
        item.addEventListener('click', () => switchSession(session.id));
        sessionList.appendChild(item);
    });
}

function escapeHtml(text) {
    const div = document.createElement('div');
    div.textContent = text;
    return div.innerHTML;
}

function formatTime(dateStr) {
    if (!dateStr) return '';
    const date = new Date(dateStr);
    const now = new Date();
    const diff = now.getTime() - date.getTime();
    
    if (diff < 60000) return '刚刚';
    if (diff < 3600000) return Math.floor(diff / 60000) + '分钟前';
    if (diff < 86400000) return Math.floor(diff / 3600000) + '小时前';
    if (diff < 604800000) return Math.floor(diff / 86400000) + '天前';
    
    return date.toLocaleDateString('zh-CN');
}

async function createNewSession() {
    try {
        console.log('创建新会话...');
        const response = await fetch('/api/session/create', {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json'
            },
            body: JSON.stringify({ username: currentUser })
        });
        const data = await response.json();
        console.log('创建会话响应:', data);
        if (data.success) {
            currentSessionId = data.sessionId;
            clearMessages();
            addMessage('您好！我是您的 AI 助手，有什么可以帮助您的吗？<br><br>💡 您可以点击下方的快捷按钮快速获取新闻资讯，也可以直接告诉我您感兴趣的话题哦！', false);
            await loadSessionList();
            console.log('新会话创建成功，ID:', currentSessionId);
        } else {
            console.error('创建会话失败:', data.message);
        }
    } catch (error) {
        console.error('创建会话失败:', error);
    }
}

async function switchSession(sessionId) {
    currentSessionId = sessionId;
    await loadMessages(sessionId);
    await loadSessionList();
}

async function loadMessages(sessionId) {
    console.log('loadMessages 被调用，接收到的 ID 为:', sessionId);
    
    if (!sessionId) {
        console.error('loadMessages: sessionId 为空或 undefined');
        addMessage('会话ID无效，无法加载历史消息', false);
        return;
    }
    
    try {
        console.log('【加载消息】sessionId:', sessionId, '类型:', typeof sessionId);
        
        const requestBody = JSON.stringify({ sessionId: sessionId });
        console.log('【加载消息】请求体:', requestBody);
        
        const response = await fetch('/api/session/messages', {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json'
            },
            body: requestBody
        });
        
        console.log('【加载消息】响应状态:', response.status);
        console.log('【加载消息】响应头:', response.headers);
        
        const responseText = await response.text();
        console.log('【加载消息】响应文本:', responseText);
        
        let data;
        try {
            data = JSON.parse(responseText);
        } catch (e) {
            console.error('【加载消息】JSON解析失败:', e);
            addMessage('服务器返回了无效的数据格式', false);
            return;
        }
        
        console.log('【加载消息】解析后的数据:', data);
        
        if (data.success) {
            clearMessages();
            if (data.messages && data.messages.length > 0) {
                data.messages.forEach(msg => {
                    addMessage(msg.content, msg.isUser);
                });
            } else {
                addMessage('您好！我是您的 AI 助手，有什么可以帮助您的吗？<br><br>💡 您可以点击下方的快捷按钮快速获取新闻资讯，也可以直接告诉我您感兴趣的话题哦！', false);
            }
        } else {
            console.error('【加载消息】失败:', data.message);
            console.error('【加载消息】完整响应对象:', data);
            const errorMessage = data.message || '服务器未提供错误详情';
            addMessage('加载历史消息失败：' + errorMessage, false);
        }
    } catch (error) {
        console.error('【加载消息】异常:', error);
        addMessage('加载历史消息失败：' + error.message, false);
    }
}

async function deleteSession(sessionId) {
    if (!confirm('确定要删除这个对话吗？')) return;
    
    try {
        const response = await fetch('/api/session/delete', {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json'
            },
            body: JSON.stringify({ sessionId: sessionId })
        });
        const data = await response.json();
        if (data.success) {
            if (currentSessionId === sessionId) {
                await initSession();
            } else {
                await loadSessionList();
            }
        }
    } catch (error) {
        console.error('删除会话失败:', error);
    }
}

function clearMessages() {
    const messagesDiv = document.getElementById('chat-messages');
    messagesDiv.innerHTML = '';
}

function logout() {
    localStorage.removeItem('username');
    window.location.href = '/login';
}

function addMessage(content, isUser) {
    const messagesDiv = document.getElementById('chat-messages');
    
    const wrapperDiv = document.createElement('div');
    wrapperDiv.className = 'message-wrapper ' + (isUser ? 'user-wrapper' : 'ai-wrapper');
    
    const avatarDiv = document.createElement('div');
    avatarDiv.className = 'message-avatar';
    avatarDiv.textContent = isUser ? '👤' : '🐙';
    
    const messageDiv = document.createElement('div');
    messageDiv.className = 'message ' + (isUser ? 'user-message' : 'ai-message');
    
    if (isUser) {
        messageDiv.textContent = content;
    } else {
        const formattedContent = formatAIResponse(content);
        messageDiv.innerHTML = formattedContent;
    }
    
    wrapperDiv.appendChild(avatarDiv);
    wrapperDiv.appendChild(messageDiv);
    messagesDiv.appendChild(wrapperDiv);
    messagesDiv.scrollTop = messagesDiv.scrollHeight;
}

function formatAIResponse(text) {
    if (!text) return '';
    
    let formatted = text;
    
    formatted = formatted.trim();
    
    let cleaned = true;
    let iterations = 0;
    while (cleaned && iterations < 10) {
        cleaned = false;
        iterations++;
        
        const originalLength = formatted.length;
        
        formatted = formatted.replace(/^\s*#{1,6}\s*\d+\.\s*/gm, '');
        
        formatted = formatted.replace(/^\s*#{1,6}\s*[一二三四五六七八九十]+[、．。]\s*/gm, '');
        
        formatted = formatted.replace(/^\s*#{1,6}\s*/gm, '');
        
        formatted = formatted.replace(/(^|\s)#{1,6}(\s|$)/gm, '$1$2');
        
        formatted = formatted.replace(/(^|\s)#{1,6}/gm, '$1');
        
        formatted = formatted.replace(/#{1,6}(\s|$)/gm, '$1');
        
        formatted = formatted.replace(/^\s*[-*•+>]\s*/gm, '');
        
        formatted = formatted.replace(/^\s*[-—–−]\s*$/gm, '');
        
        formatted = formatted.replace(/\*\*/g, '');
        
        formatted = formatted.replace(/\*/g, '');
        
        formatted = formatted.replace(/`{1,3}[\s\S]*?`{1,3}/g, '');
        
        formatted = formatted.replace(/\[([^\]]+)\]\([^)]+\)/g, '$1');
        
        formatted = formatted.replace(/~~/g, '');
        
        formatted = formatted.replace(/===/g, '');
        
        formatted = formatted.replace(/---/g, '');
        
        formatted = formatted.replace(/___/g, '');
        
        formatted = formatted.replace(/\s{2,}/g, ' ');
        
        if (formatted.length !== originalLength) {
            cleaned = true;
        }
    }
    
    formatted = formatted.replace(/\n{3,}/g, '\n\n');
    
    formatted = formatted.replace(/\n/g, '<br>');
    
    const emojis = [
        { pattern: /天气|气温|温度|下雨|晴天|阴天|刮风|雾霾/gi, emoji: '🌤️ ' },
        { pattern: /你好|您好|嗨|哈喽|Hi|Hello/gi, emoji: '😊 ' },
        { pattern: /谢谢|感谢|多谢|辛苦了/gi, emoji: '🙏 ' },
        { pattern: /抱歉|对不起|不好意思|打扰了/gi, emoji: '😅 ' },
        { pattern: /开心|高兴|太棒了|好棒|厉害|优秀/gi, emoji: '😄 ' },
        { pattern: /问题|疑问|问一下|困惑/gi, emoji: '❓ ' },
        { pattern: /答案|回答|回复|解答/gi, emoji: '💡 ' },
        { pattern: /建议|提示|推荐|想法/gi, emoji: '💭 ' },
        { pattern: /失败|错误|不行|出错/gi, emoji: '⚠️ ' },
        { pattern: /成功|完成|好的|没问题|搞定/gi, emoji: '✅ ' },
        { pattern: /喜欢|爱|可爱|心动/gi, emoji: '💖 ' },
        { pattern: /学习|知识|了解|研究|教程/gi, emoji: '📚 ' },
        { pattern: /工作|任务|努力|奋斗|项目/gi, emoji: '💪 ' },
        { pattern: /休息|放松|睡觉|晚安/gi, emoji: '🌙 ' },
        { pattern: /吃饭|美食|好吃|餐厅/gi, emoji: '🍽️ ' },
        { pattern: /旅行|游玩|风景|景点/gi, emoji: '✈️ ' },
        { pattern: /音乐|歌曲|听歌|唱歌/gi, emoji: '🎵 ' },
        { pattern: /电影|电视|好看|追剧/gi, emoji: '🎬 ' },
        { pattern: /路线|导航|位置|地址/gi, emoji: '🗺️ ' },
        { pattern: /新闻|资讯|头条|热点/gi, emoji: '📰 ' },
        { pattern: /时间|日期|日程|安排/gi, emoji: '⏰ ' },
        { pattern: /帮助|协助|服务/gi, emoji: '🤝 ' },
        { pattern: /加油|鼓励|支持/gi, emoji: '💪 ' },
        { pattern: /有趣|好玩|精彩/gi, emoji: '🎉 ' },
        { pattern: /思考|分析|考虑/gi, emoji: '🤔 ' },
        { pattern: /总结|概括|要点/gi, emoji: '📝 ' },
        { pattern: /庆祝|恭喜|祝福/gi, emoji: '🎊 ' },
        { pattern: /再见|拜拜|下次见/gi, emoji: '👋 ' }
    ];
    
    let hasEmoji = false;
    emojis.forEach(item => {
        if (!hasEmoji && item.pattern.test(formatted)) {
            hasEmoji = true;
            if (!formatted.startsWith(item.emoji)) {
                formatted = item.emoji + formatted;
            }
        }
    });
    
    if (!hasEmoji && formatted.length > 0) {
        const defaultEmojis = ['✨ ', '🌟 ', '💫 ', '😊 ', '👋 ', '💬 ', '🔍 ', '🎈 ', '🌈 ', '🌸 '];
        const randomEmoji = defaultEmojis[Math.floor(Math.random() * defaultEmojis.length)];
        formatted = randomEmoji + formatted;
    }
    
    return formatted;
}

function sendTopic(topic) {
    const input = document.getElementById('message-input');
    input.value = topic;
    sendMessage();
}

async function sendMessage() {
    const input = document.getElementById('message-input');
    const sendBtn = document.getElementById('send-btn');
    const loadingDiv = document.getElementById('loading');
    
    const message = input.value.trim();
    if (!message) return;
    
    // 确保有当前会话ID
    if (!currentSessionId) {
        console.log('没有当前会话，创建新会话...');
        await createNewSession();
        if (!currentSessionId) {
            console.error('创建会话失败，无法发送消息');
            addMessage('抱歉，无法创建会话，请刷新页面重试', false);
            return;
        }
    }
    
    addMessage(message, true);
    input.value = '';
    input.disabled = true;
    sendBtn.disabled = true;
    loadingDiv.classList.remove('hidden');
    
    try {
        console.log('发送消息:', message);
        console.log('当前会话ID:', currentSessionId);
        console.log('用户名:', currentUser);
        
        const response = await fetch('/api/chat', {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json'
            },
            body: JSON.stringify({ 
                message: message,
                username: currentUser,
                sessionId: String(currentSessionId)
            })
        });
        
        console.log('响应状态:', response.status);
        const data = await response.json();
        console.log('响应数据:', data);
        
        if (data.success) {
            addMessage(data.message, false);
            await loadSessionList();
        } else {
            addMessage(data.message || '发送失败', false);
        }
    } catch (error) {
        console.error('发送失败:', error);
        addMessage('发送失败：' + error.message, false);
    } finally {
        input.disabled = false;
        sendBtn.disabled = false;
        loadingDiv.classList.add('hidden');
        input.focus();
    }
}

document.getElementById('send-btn').addEventListener('click', sendMessage);

document.getElementById('message-input').addEventListener('keypress', function(e) {
    if (e.key === 'Enter') {
        sendMessage();
    }
});
