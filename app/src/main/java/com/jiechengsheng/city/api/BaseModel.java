package com.jiechengsheng.city.api;

import io.reactivex.Observable;
import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.disposables.CompositeDisposable;
import io.reactivex.schedulers.Schedulers;

public class BaseModel {
    protected RetrofitApi mRetrofit;
    private final CompositeDisposable compositeDisposable = new CompositeDisposable();

    public BaseModel() {
        RetrofitManager mManager = RetrofitManager.getManager();
        this.mRetrofit = mManager.getRetrofit().create(RetrofitApi.class);
    }

    public CompositeDisposable getCompositeDisposable() {
        return compositeDisposable;
    }

    protected <T> void dealResponse(Observable<JcsResponse<T>> observable, BaseObserver<T> observer) {
        observable.observeOn(AndroidSchedulers.mainThread()).subscribeOn(Schedulers.io())
                .doOnSubscribe(compositeDisposable::add)
                .subscribe(observer);
    }
}
