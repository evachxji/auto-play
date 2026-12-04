package com.tencent.qqmusic.third.api.contract;

import android.os.Bundle;
import com.tencent.qqmusic.third.api.contract.IQQMusicApiCallback;

interface IQQMusicApi {
    Bundle execute(String method, in Bundle args);
    void executeAsync(String method, in Bundle args, IQQMusicApiCallback callback);
}
