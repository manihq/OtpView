# OtpView is inflated from XML, so keep its constructors.
-keep class com.maniramesh.otpview.OtpView {
    public <init>(android.content.Context, android.util.AttributeSet);
    public <init>(android.content.Context, android.util.AttributeSet, int);
}
