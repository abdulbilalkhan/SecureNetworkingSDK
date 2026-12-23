package com.secure.network.sdk;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import okhttp3.CertificatePinner;
import okhttp3.HttpUrl;
import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.Call;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.security.KeyStore;
import java.security.cert.Certificate;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/** Thread-safe singleton HTTP client. All callbacks are delivered on Android's main thread. */
public final class SecureNetworkSDK {
    private static volatile SecureNetworkSDK instance;
    private final Context appContext; private volatile SecureNetworkConfig config; private volatile OkHttpClient client;
    private final Handler main=new Handler(Looper.getMainLooper());
    private final Map<String,Call> calls=new ConcurrentHashMap<>();
    private volatile NetworkStateListener networkListener;
    private SecureNetworkSDK(Context context,SecureNetworkConfig config){appContext=context.getApplicationContext();this.config=config;client=createClient(config);}
    public static synchronized void initialize(Context context,SecureNetworkConfig config){if(context==null||config==null)throw new IllegalArgumentException("Context and config are required");if(instance!=null)throw new IllegalStateException("SDK already initialized");instance=new SecureNetworkSDK(context,config);}
    public static SecureNetworkSDK getInstance(){if(instance==null)throw new IllegalStateException("Call initialize() from Application.onCreate() first");return instance;}
    /** Switch atomically to a fully validated config and cancel requests using the previous environment. */
    public synchronized void switchEnvironment(SecureNetworkConfig next){if(next==null)throw new IllegalArgumentException("config required");OkHttpClient replacement=createClient(next);cancelAll();client=replacement;config=next;log("Environment switched: "+next.environment);}
    public Environment getEnvironment(){return config.environment;}
    public String getBaseUrl(){return config.baseUrl;}
    public void setNetworkStateListener(NetworkStateListener listener){networkListener=listener;}
    public boolean isNetworkAvailable(){
        ConnectivityManager cm=(ConnectivityManager)appContext.getSystemService(Context.CONNECTIVITY_SERVICE);if(cm==null)return false;
        try { if(Build.VERSION.SDK_INT>=23){Network n=cm.getActiveNetwork();if(n==null)return false;NetworkCapabilities c=cm.getNetworkCapabilities(n);return c!=null&&c.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)&&c.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);} android.net.NetworkInfo i=cm.getActiveNetworkInfo();return i!=null&&i.isConnected(); } catch(SecurityException e){return false;}
    }
    /** @return request identifier usable with cancelRequest(). */
    public String request(ApiRequest api,ApiCallback callback){
        if(api==null||callback==null)throw new IllegalArgumentException("request and callback required");
        final String id=UUID.randomUUID().toString();
        if(!isNetworkAvailable()){deliverError(callback,new NetworkError(NetworkError.Type.NO_INTERNET,"No validated internet connection",0,null,null,id));notifyNetwork(false);return id;}
        final SecureNetworkConfig active=config; final OkHttpClient activeClient=client;
        HttpUrl base=HttpUrl.parse(active.baseUrl); HttpUrl.Builder ub=base.newBuilder();
        for(String segment:api.endpoint.split("/")) if(!segment.isEmpty()) ub.addPathSegment(segment);
        for(Map.Entry<String,String> q:api.query.entrySet())ub.addQueryParameter(q.getKey(),q.getValue());
        HttpUrl url=ub.build(); RequestBody body=null;
        if(api.uploadFile!=null){body=new MultipartBody.Builder().setType(MultipartBody.FORM).addFormDataPart(api.uploadField,api.uploadFile.getName(),RequestBody.create(api.uploadFile,MediaType.parse("application/octet-stream"))).build();}
        else if(api.body!=null){body=RequestBody.create(api.body,MediaType.parse(api.contentType));}
        Request.Builder rb=new Request.Builder().url(url).header("X-Request-ID",id);
        for(Map.Entry<String,String> h:api.headers.entrySet())rb.header(h.getKey(),h.getValue());
        switch(api.method){case GET:rb.get();break;case HEAD:rb.head();break;case POST:rb.post(body==null?RequestBody.create(new byte[0],null):body);break;case PUT:rb.put(body==null?RequestBody.create(new byte[0],null):body);break;case PATCH:rb.patch(body==null?RequestBody.create(new byte[0],null):body);break;case DELETE:if(body==null)rb.delete();else rb.delete(body);break;case OPTIONS:rb.method("OPTIONS",body);break;}
        Request request=rb.build();Call call=activeClient.newCall(request);calls.put(id,call);log("Request "+id+" "+api.method+" host="+url.host());
        call.enqueue(new okhttp3.Callback(){
            @Override public void onFailure(Call c,IOException e){calls.remove(id);NetworkError.Type t;if(c.isCanceled())t=NetworkError.Type.CANCELLED;else if(hasCause(e,javax.net.ssl.SSLException.class))t=NetworkError.Type.SSL;else if(e instanceof SocketTimeoutException)t=NetworkError.Type.TIMEOUT;else if(e instanceof UnknownHostException)t=NetworkError.Type.NO_INTERNET;else t=NetworkError.Type.UNKNOWN;deliverError(callback,new NetworkError(t,safeMessage(t),0,e,null,id));if(t==NetworkError.Type.NO_INTERNET)notifyNetwork(false);}
            @Override public void onResponse(Call c,Response r){calls.remove(id);try(Response response=r){byte[] responseBytes=response.body()!=null?response.body().bytes():new byte[0];String responseText=api.binaryResponse?null:new String(responseBytes,java.nio.charset.StandardCharsets.UTF_8);Map<String,String> hs=new LinkedHashMap<>();for(String name:response.headers().names())hs.put(name,response.header(name));ApiResponse result=new ApiResponse(response.code(),responseText,responseBytes,hs,id);notifyNetwork(true);log("Response "+id+" status="+response.code());if(result.isSuccessful())main.post(()->callback.onSuccess(result));else deliverError(callback,new NetworkError(NetworkError.Type.HTTP,"HTTP "+response.code(),response.code(),null,responseText,id));}catch(Exception e){deliverError(callback,new NetworkError(NetworkError.Type.PARSING,"Unable to read response",r.code(),e,null,id));}}
        });return id;
    }
    public void cancelRequest(String requestId){Call c=calls.remove(requestId);if(c!=null)c.cancel();}
    public void cancelAll(){for(Call c:calls.values())c.cancel();calls.clear();}
    private OkHttpClient createClient(SecureNetworkConfig c){
        OkHttpClient.Builder b=new OkHttpClient.Builder().connectTimeout(c.connectMs,TimeUnit.MILLISECONDS).readTimeout(c.readMs,TimeUnit.MILLISECONDS).writeTimeout(c.writeMs,TimeUnit.MILLISECONDS).callTimeout(c.callMs,TimeUnit.MILLISECONDS).retryOnConnectionFailure(false).followRedirects(false).followSslRedirects(false);
        if(c.pinning){String host=HttpUrl.parse(c.baseUrl).host();CertificatePinner.Builder p=new CertificatePinner.Builder();for(String pin:c.pins)p.add(host,pin);b.certificatePinner(p.build());}
        if(c.privateCa!=null){try{X509TrustManager system=systemTrustManager();X509TrustManager extra=privateTrustManager(c.privateCa);X509TrustManager combined=new CompositeTrustManager(system,extra);SSLContext ssl=SSLContext.getInstance("TLS");ssl.init(null,new TrustManager[]{combined},null);b.sslSocketFactory(ssl.getSocketFactory(),combined);}catch(Exception e){throw new IllegalArgumentException("Unable to initialize additional private CA",e);}}
        return b.build();
    }
    private X509TrustManager systemTrustManager() throws Exception {javax.net.ssl.TrustManagerFactory tmf=javax.net.ssl.TrustManagerFactory.getInstance(javax.net.ssl.TrustManagerFactory.getDefaultAlgorithm());tmf.init((KeyStore)null);for(TrustManager tm:tmf.getTrustManagers())if(tm instanceof X509TrustManager)return (X509TrustManager)tm;throw new IllegalStateException("No system X509 trust manager");}
    private X509TrustManager privateTrustManager(byte[] bytes) throws Exception {CertificateFactory cf=CertificateFactory.getInstance("X.509");Certificate cert=cf.generateCertificate(new ByteArrayInputStream(bytes));KeyStore ks=KeyStore.getInstance(KeyStore.getDefaultType());ks.load(null);ks.setCertificateEntry("private-ca",cert);javax.net.ssl.TrustManagerFactory tmf=javax.net.ssl.TrustManagerFactory.getInstance(javax.net.ssl.TrustManagerFactory.getDefaultAlgorithm());tmf.init(ks);for(TrustManager tm:tmf.getTrustManagers())if(tm instanceof X509TrustManager)return (X509TrustManager)tm;throw new IllegalStateException("No X509 trust manager");}
    private static final class CompositeTrustManager implements X509TrustManager {
        private final X509TrustManager system,extra;CompositeTrustManager(X509TrustManager s,X509TrustManager e){system=s;extra=e;}
        public void checkClientTrusted(X509Certificate[] c,String a)throws java.security.cert.CertificateException{system.checkClientTrusted(c,a);}
        public void checkServerTrusted(X509Certificate[] c,String a)throws java.security.cert.CertificateException{try{system.checkServerTrusted(c,a);}catch(java.security.cert.CertificateException systemFailure){try{extra.checkServerTrusted(c,a);}catch(java.security.cert.CertificateException privateFailure){systemFailure.addSuppressed(privateFailure);throw systemFailure;}}}
        public X509Certificate[] getAcceptedIssuers(){X509Certificate[] a=system.getAcceptedIssuers(),b=extra.getAcceptedIssuers(),all=new X509Certificate[a.length+b.length];System.arraycopy(a,0,all,0,a.length);System.arraycopy(b,0,all,a.length,b.length);return all;}
    }
    private boolean hasCause(Throwable t,Class<?> type){for(Throwable x=t;x!=null;x=x.getCause())if(type.isInstance(x))return true;return false;}
    private void deliverError(ApiCallback cb,NetworkError e){main.post(()->cb.onError(e));}
    private void notifyNetwork(boolean available){NetworkStateListener l=networkListener;if(l!=null)main.post(()->l.onNetworkAvailable(available));}
    private void log(String message){if(config.logs)Log.d("SecureNetworkSDK",message);}
    private String safeMessage(NetworkError.Type t){switch(t){case SSL:return "Secure connection validation failed";case TIMEOUT:return "Request timed out";case NO_INTERNET:return "Host could not be reached; check network or DNS";case CANCELLED:return "Request cancelled";default:return "Network request failed";}}
}
