package com.jiechengsheng.city.widget;

import android.content.Context;
import android.util.AttributeSet;

import com.shuyu.gsyvideoplayer.video.StandardGSYVideoPlayer;

/**
 * 统一的新闻视频播放器，基于工程中已有的 GSYVideoPlayer。
 * 移除了旧的饺子播放器依赖，避免同时打包两份 ijkplayer 内核。
 */
public class JcsVideoPlayer extends StandardGSYVideoPlayer {
    /** 仅在数据源准备后触发播放，避免页面恢复时播放空地址。 */
    private boolean mHasSetUp = false;

    public JcsVideoPlayer(Context context) {
        super(context);
    }

    public JcsVideoPlayer(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    /** 本地 raw 视频交给播放器直接读取，跳过面向 HTTP 的代理缓存。 */
    public void setUp(String url, String title) {
        setUp(url, !url.startsWith("android.resource://"), title);
        mHasSetUp = true;
    }

    /** 页面显示时播放已设置的数据源。 */
    public void startVideo() {
        if (mHasSetUp) {
            startPlayLogic();
        }
    }
}
