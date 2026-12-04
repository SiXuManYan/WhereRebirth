// 随包页面只切换语言和标题，不请求服务器。
const language = new URLSearchParams(location.search).get('lang') || navigator.language;
document.documentElement.lang = language.toLowerCase().startsWith('zh') ? 'zh-CN' : 'en';
document.title = document.querySelector(document.documentElement.lang === 'zh-CN' ? 'h1.zh' : 'h1.en').textContent;
