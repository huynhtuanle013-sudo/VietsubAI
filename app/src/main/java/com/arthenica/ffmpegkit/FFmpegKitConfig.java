package com.arthenica.ffmpegkit;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.util.SparseArray;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.StringTokenizer;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import o.AbstractC0659Wh;
import o.AbstractC1329kK;
import o.C;
import o.My;
import org.schabi.newpipe.extractor.stream.Stream;

/* JADX INFO: loaded from: classes.dex */
public class FFmpegKitConfig {
    static final String FFMPEG_KIT_NAMED_PIPE_PREFIX = "fk_pipe_";
    static final String TAG = "ffmpeg-kit";
    private static Level activeLogLevel;
    private static int asyncConcurrencyLimit;
    private static ExecutorService asyncExecutorService;
    private static FFmpegSessionCompleteCallback globalFFmpegSessionCompleteCallback;
    private static FFprobeSessionCompleteCallback globalFFprobeSessionCompleteCallback;
    private static LogCallback globalLogCallback;
    private static LogRedirectionStrategy globalLogRedirectionStrategy;
    private static MediaInformationSessionCompleteCallback globalMediaInformationSessionCompleteCallback;
    private static StatisticsCallback globalStatisticsCallback;
    private static final SparseArray<SAFProtocolUrl> safFileDescriptorMap;
    private static final SparseArray<SAFProtocolUrl> safIdMap;
    private static final List<Session> sessionHistoryList;
    private static final Object sessionHistoryLock;
    private static final Map<Long, Session> sessionHistoryMap;
    private static int sessionHistorySize;
    private static final AtomicInteger uniqueIdGenerator;

    /* JADX INFO: renamed from: com.arthenica.ffmpegkit.FFmpegKitConfig$2, reason: invalid class name */
    public static /* synthetic */ class AnonymousClass2 {
        static final /* synthetic */ int[] $SwitchMap$com$arthenica$ffmpegkit$Level;
        static final /* synthetic */ int[] $SwitchMap$com$arthenica$ffmpegkit$LogRedirectionStrategy;

        static {
            int[] iArr = new int[Level.values().length];
            $SwitchMap$com$arthenica$ffmpegkit$Level = iArr;
            try {
                iArr[Level.AV_LOG_QUIET.ordinal()] = 1;
            } catch (NoSuchFieldError unused) {
            }
            try {
                $SwitchMap$com$arthenica$ffmpegkit$Level[Level.AV_LOG_TRACE.ordinal()] = 2;
            } catch (NoSuchFieldError unused2) {
            }
            try {
                $SwitchMap$com$arthenica$ffmpegkit$Level[Level.AV_LOG_DEBUG.ordinal()] = 3;
            } catch (NoSuchFieldError unused3) {
            }
            try {
                $SwitchMap$com$arthenica$ffmpegkit$Level[Level.AV_LOG_INFO.ordinal()] = 4;
            } catch (NoSuchFieldError unused4) {
            }
            try {
                $SwitchMap$com$arthenica$ffmpegkit$Level[Level.AV_LOG_WARNING.ordinal()] = 5;
            } catch (NoSuchFieldError unused5) {
            }
            try {
                $SwitchMap$com$arthenica$ffmpegkit$Level[Level.AV_LOG_ERROR.ordinal()] = 6;
            } catch (NoSuchFieldError unused6) {
            }
            try {
                $SwitchMap$com$arthenica$ffmpegkit$Level[Level.AV_LOG_FATAL.ordinal()] = 7;
            } catch (NoSuchFieldError unused7) {
            }
            try {
                $SwitchMap$com$arthenica$ffmpegkit$Level[Level.AV_LOG_PANIC.ordinal()] = 8;
            } catch (NoSuchFieldError unused8) {
            }
            try {
                $SwitchMap$com$arthenica$ffmpegkit$Level[Level.AV_LOG_STDERR.ordinal()] = 9;
            } catch (NoSuchFieldError unused9) {
            }
            try {
                $SwitchMap$com$arthenica$ffmpegkit$Level[Level.AV_LOG_VERBOSE.ordinal()] = 10;
            } catch (NoSuchFieldError unused10) {
            }
            int[] iArr2 = new int[LogRedirectionStrategy.values().length];
            $SwitchMap$com$arthenica$ffmpegkit$LogRedirectionStrategy = iArr2;
            try {
                iArr2[LogRedirectionStrategy.NEVER_PRINT_LOGS.ordinal()] = 1;
            } catch (NoSuchFieldError unused11) {
            }
            try {
                $SwitchMap$com$arthenica$ffmpegkit$LogRedirectionStrategy[LogRedirectionStrategy.PRINT_LOGS_WHEN_GLOBAL_CALLBACK_NOT_DEFINED.ordinal()] = 2;
            } catch (NoSuchFieldError unused12) {
            }
            try {
                $SwitchMap$com$arthenica$ffmpegkit$LogRedirectionStrategy[LogRedirectionStrategy.PRINT_LOGS_WHEN_SESSION_CALLBACK_NOT_DEFINED.ordinal()] = 3;
            } catch (NoSuchFieldError unused13) {
            }
            try {
                $SwitchMap$com$arthenica$ffmpegkit$LogRedirectionStrategy[LogRedirectionStrategy.PRINT_LOGS_WHEN_NO_CALLBACKS_DEFINED.ordinal()] = 4;
            } catch (NoSuchFieldError unused14) {
            }
            try {
                $SwitchMap$com$arthenica$ffmpegkit$LogRedirectionStrategy[LogRedirectionStrategy.ALWAYS_PRINT_LOGS.ordinal()] = 5;
            } catch (NoSuchFieldError unused15) {
            }
        }
    }

    public static class SAFProtocolUrl {
        private final ContentResolver contentResolver;
        private final String openMode;
        private ParcelFileDescriptor parcelFileDescriptor;
        private final Integer safId;
        private final Uri uri;

        public SAFProtocolUrl(Integer num, Uri uri, String str, ContentResolver contentResolver) {
            this.safId = num;
            this.uri = uri;
            this.openMode = str;
            this.contentResolver = contentResolver;
        }

        public ContentResolver getContentResolver() {
            return this.contentResolver;
        }

        public String getOpenMode() {
            return this.openMode;
        }

        public ParcelFileDescriptor getParcelFileDescriptor() {
            return this.parcelFileDescriptor;
        }

        public Integer getSafId() {
            return this.safId;
        }

        public Uri getUri() {
            return this.uri;
        }

        public void setParcelFileDescriptor(ParcelFileDescriptor parcelFileDescriptor) {
            this.parcelFileDescriptor = parcelFileDescriptor;
        }
    }

    static {
        int i = AbstractC0659Wh.a;
        C.a.add("com.arthenica");
        NativeLoader.loadFFmpegKit(NativeLoader.loadFFmpeg());
        uniqueIdGenerator = new AtomicInteger(1);
        activeLogLevel = Level.from(NativeLoader.loadLogLevel());
        asyncConcurrencyLimit = 10;
        asyncExecutorService = Executors.newFixedThreadPool(10);
        sessionHistorySize = 10;
        sessionHistoryMap = new LinkedHashMap<Long, Session>() { // from class: com.arthenica.ffmpegkit.FFmpegKitConfig.1
            @Override // java.util.LinkedHashMap
            public boolean removeEldestEntry(Map.Entry<Long, Session> entry) {
                return size() > FFmpegKitConfig.sessionHistorySize;
            }
        };
        sessionHistoryList = new LinkedList();
        sessionHistoryLock = new Object();
        globalLogCallback = null;
        globalStatisticsCallback = null;
        globalFFmpegSessionCompleteCallback = null;
        globalFFprobeSessionCompleteCallback = null;
        globalMediaInformationSessionCompleteCallback = null;
        safIdMap = new SparseArray<>();
        safFileDescriptorMap = new SparseArray<>();
        globalLogRedirectionStrategy = LogRedirectionStrategy.PRINT_LOGS_WHEN_NO_CALLBACKS_DEFINED;
        String strLoadPackageName = NativeLoader.loadPackageName();
        String strLoadAbi = NativeLoader.loadAbi();
        AbstractC1329kK.s(AbstractC1329kK.m("Loaded ffmpeg-kit-", strLoadPackageName, "-", strLoadAbi, "-"), NativeLoader.loadVersion(), "-", NativeLoader.loadBuildDate(), ".");
    }

    private FFmpegKitConfig() {
    }

    public static void addSession(Session session) {
        synchronized (sessionHistoryLock) {
            try {
                Map<Long, Session> map = sessionHistoryMap;
                if (!map.containsKey(Long.valueOf(session.getSessionId()))) {
                    map.put(Long.valueOf(session.getSessionId()), session);
                    sessionHistoryList.add(session);
                    deleteExpiredSessions();
                }
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public static String argumentsToString(String[] strArr) {
        if (strArr == null) {
            return "null";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < strArr.length; i++) {
            if (i > 0) {
                sb.append(Stream.ID_UNKNOWN);
            }
            sb.append(strArr[i]);
        }
        return sb.toString();
    }

    public static void asyncFFmpegExecute(FFmpegSession fFmpegSession) {
        fFmpegSession.setFuture(asyncExecutorService.submit(new AsyncFFmpegExecuteTask(fFmpegSession)));
    }

    public static void asyncFFprobeExecute(FFprobeSession fFprobeSession) {
        fFprobeSession.setFuture(asyncExecutorService.submit(new AsyncFFprobeExecuteTask(fFprobeSession)));
    }

    public static void asyncGetMediaInformationExecute(MediaInformationSession mediaInformationSession, int i) {
        mediaInformationSession.setFuture(asyncExecutorService.submit(new AsyncGetMediaInformationTask(mediaInformationSession, Integer.valueOf(i))));
    }

    public static void clearSessions() {
        synchronized (sessionHistoryLock) {
            sessionHistoryList.clear();
            sessionHistoryMap.clear();
        }
    }

    public static void closeFFmpegPipe(String str) {
        File file = new File(str);
        if (file.exists()) {
            file.delete();
        }
    }

    private static void deleteExpiredSessions() {
        while (true) {
            List<Session> list = sessionHistoryList;
            if (list.size() <= sessionHistorySize) {
                return;
            }
            try {
                Session sessionRemove = list.remove(0);
                if (sessionRemove != null) {
                    sessionHistoryMap.remove(Long.valueOf(sessionRemove.getSessionId()));
                }
            } catch (IndexOutOfBoundsException unused) {
            }
        }
    }

    private static native void disableNativeRedirection();

    public static void disableRedirection() {
        disableNativeRedirection();
    }

    public static void enableFFmpegSessionCompleteCallback(FFmpegSessionCompleteCallback fFmpegSessionCompleteCallback) {
        globalFFmpegSessionCompleteCallback = fFmpegSessionCompleteCallback;
    }

    public static void enableFFprobeSessionCompleteCallback(FFprobeSessionCompleteCallback fFprobeSessionCompleteCallback) {
        globalFFprobeSessionCompleteCallback = fFprobeSessionCompleteCallback;
    }

    public static void enableLogCallback(LogCallback logCallback) {
        globalLogCallback = logCallback;
    }

    public static void enableMediaInformationSessionCompleteCallback(MediaInformationSessionCompleteCallback mediaInformationSessionCompleteCallback) {
        globalMediaInformationSessionCompleteCallback = mediaInformationSessionCompleteCallback;
    }

    private static native void enableNativeRedirection();

    public static void enableRedirection() {
        enableNativeRedirection();
    }

    public static void enableStatisticsCallback(StatisticsCallback statisticsCallback) {
        globalStatisticsCallback = statisticsCallback;
    }

    public static String extractExtensionFromSafDisplayName(String str) {
        try {
            return new StringTokenizer(str.lastIndexOf(".") >= 0 ? str.substring(str.lastIndexOf(".")) : str, " .").nextToken();
        } catch (Exception e) {
            String strA = AbstractC0659Wh.a(e);
            StringBuilder sb = new StringBuilder("Failed to extract extension from saf display name: ");
            sb.append(str);
            sb.append(".");
            sb.append(strA);
            return "raw";
        }
    }

    public static void ffmpegExecute(FFmpegSession fFmpegSession) {
        fFmpegSession.startRunning();
        try {
            fFmpegSession.complete(new ReturnCode(nativeFFmpegExecute(fFmpegSession.getSessionId(), fFmpegSession.getArguments())));
        } catch (Exception e) {
            fFmpegSession.fail(e);
            String strArgumentsToString = argumentsToString(fFmpegSession.getArguments());
            String strA = AbstractC0659Wh.a(e);
            StringBuilder sb = new StringBuilder("FFmpeg execute failed: ");
            sb.append(strArgumentsToString);
            sb.append(".");
            sb.append(strA);
        }
    }

    public static void ffprobeExecute(FFprobeSession fFprobeSession) {
        fFprobeSession.startRunning();
        try {
            fFprobeSession.complete(new ReturnCode(nativeFFprobeExecute(fFprobeSession.getSessionId(), fFprobeSession.getArguments())));
        } catch (Exception e) {
            fFprobeSession.fail(e);
            String strArgumentsToString = argumentsToString(fFprobeSession.getArguments());
            String strA = AbstractC0659Wh.a(e);
            StringBuilder sb = new StringBuilder("FFprobe execute failed: ");
            sb.append(strArgumentsToString);
            sb.append(".");
            sb.append(strA);
        }
    }

    public static int getAsyncConcurrencyLimit() {
        return asyncConcurrencyLimit;
    }

    public static String getBuildDate() {
        return getNativeBuildDate();
    }

    public static FFmpegSessionCompleteCallback getFFmpegSessionCompleteCallback() {
        return globalFFmpegSessionCompleteCallback;
    }

    public static List<FFmpegSession> getFFmpegSessions() {
        LinkedList linkedList = new LinkedList();
        synchronized (sessionHistoryLock) {
            try {
                for (Session session : sessionHistoryList) {
                    if (session.isFFmpeg()) {
                        linkedList.add((FFmpegSession) session);
                    }
                }
            } catch (Throwable th) {
                throw th;
            }
        }
        return linkedList;
    }

    public static String getFFmpegVersion() {
        return getNativeFFmpegVersion();
    }

    public static FFprobeSessionCompleteCallback getFFprobeSessionCompleteCallback() {
        return globalFFprobeSessionCompleteCallback;
    }

    public static List<FFprobeSession> getFFprobeSessions() {
        LinkedList linkedList = new LinkedList();
        synchronized (sessionHistoryLock) {
            try {
                for (Session session : sessionHistoryList) {
                    if (session.isFFprobe()) {
                        linkedList.add((FFprobeSession) session);
                    }
                }
            } catch (Throwable th) {
                throw th;
            }
        }
        return linkedList;
    }

    public static Session getLastCompletedSession() {
        synchronized (sessionHistoryLock) {
            try {
                for (int size = sessionHistoryList.size() - 1; size >= 0; size--) {
                    Session session = sessionHistoryList.get(size);
                    if (session.getState() == SessionState.COMPLETED) {
                        return session;
                    }
                }
                return null;
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public static Session getLastSession() {
        synchronized (sessionHistoryLock) {
            try {
                List<Session> list = sessionHistoryList;
                if (list.size() <= 0) {
                    return null;
                }
                return list.get(list.size() - 1);
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public static Level getLogLevel() {
        return activeLogLevel;
    }

    public static LogRedirectionStrategy getLogRedirectionStrategy() {
        return globalLogRedirectionStrategy;
    }

    public static void getMediaInformationExecute(MediaInformationSession mediaInformationSession, int i) {
        mediaInformationSession.startRunning();
        try {
            ReturnCode returnCode = new ReturnCode(nativeFFprobeExecute(mediaInformationSession.getSessionId(), mediaInformationSession.getArguments()));
            mediaInformationSession.complete(returnCode);
            if (returnCode.isValueSuccess()) {
                List<Log> allLogs = mediaInformationSession.getAllLogs(i);
                StringBuilder sb = new StringBuilder();
                int size = allLogs.size();
                for (int i2 = 0; i2 < size; i2++) {
                    Log log = allLogs.get(i2);
                    if (log.getLevel() == Level.AV_LOG_STDERR) {
                        sb.append(log.getMessage());
                    }
                }
                mediaInformationSession.setMediaInformation(MediaInformationJsonParser.fromWithError(sb.toString()));
            }
        } catch (Exception e) {
            mediaInformationSession.fail(e);
            String strArgumentsToString = argumentsToString(mediaInformationSession.getArguments());
            String strA = AbstractC0659Wh.a(e);
            StringBuilder sb2 = new StringBuilder("Get media information execute failed: ");
            sb2.append(strArgumentsToString);
            sb2.append(".");
            sb2.append(strA);
        }
    }

    public static MediaInformationSessionCompleteCallback getMediaInformationSessionCompleteCallback() {
        return globalMediaInformationSessionCompleteCallback;
    }

    public static List<MediaInformationSession> getMediaInformationSessions() {
        LinkedList linkedList = new LinkedList();
        synchronized (sessionHistoryLock) {
            try {
                for (Session session : sessionHistoryList) {
                    if (session.isMediaInformation()) {
                        linkedList.add((MediaInformationSession) session);
                    }
                }
            } catch (Throwable th) {
                throw th;
            }
        }
        return linkedList;
    }

    private static native String getNativeBuildDate();

    private static native String getNativeFFmpegVersion();

    public static native int getNativeLogLevel();

    private static native String getNativeVersion();

    /* JADX WARN: Code duplicated, block: B:17:0x002e  */
    public static String getSafParameter(Context context, Uri uri, String str) {
        String string;
        try {
            Cursor cursorQuery = context.getContentResolver().query(uri, null, null, null, null);
            if (cursorQuery != null) {
                try {
                    if (cursorQuery.moveToFirst()) {
                        string = cursorQuery.getString(cursorQuery.getColumnIndex("_display_name"));
                    } else {
                        string = "unknown";
                    }
                } catch (Throwable th) {
                    try {
                        cursorQuery.close();
                    } catch (Throwable th2) {
                        th.addSuppressed(th2);
                    }
                    throw th;
                }
            } else {
                string = "unknown";
            }
            if (cursorQuery != null) {
                cursorQuery.close();
            }
            int andIncrement = uniqueIdGenerator.getAndIncrement();
            safIdMap.put(andIncrement, new SAFProtocolUrl(Integer.valueOf(andIncrement), uri, str, context.getContentResolver()));
            return "saf:" + andIncrement + "." + extractExtensionFromSafDisplayName(string);
        } catch (Throwable th3) {
            String string2 = uri.toString();
            String strA = AbstractC0659Wh.a(th3);
            StringBuilder sb = new StringBuilder("Failed to get _display_name column for ");
            sb.append(string2);
            sb.append(".");
            sb.append(strA);
            throw th3;
        }
    }

    public static String getSafParameterForRead(Context context, Uri uri) {
        return getSafParameter(context, uri, "r");
    }

    public static String getSafParameterForWrite(Context context, Uri uri) {
        return getSafParameter(context, uri, "w");
    }

    public static Session getSession(long j) {
        Session session;
        synchronized (sessionHistoryLock) {
            session = sessionHistoryMap.get(Long.valueOf(j));
        }
        return session;
    }

    public static int getSessionHistorySize() {
        return sessionHistorySize;
    }

    public static List<Session> getSessions() {
        LinkedList linkedList;
        synchronized (sessionHistoryLock) {
            linkedList = new LinkedList(sessionHistoryList);
        }
        return linkedList;
    }

    public static List<Session> getSessionsByState(SessionState sessionState) {
        LinkedList linkedList = new LinkedList();
        synchronized (sessionHistoryLock) {
            try {
                for (Session session : sessionHistoryList) {
                    if (session.getState() == sessionState) {
                        linkedList.add(session);
                    }
                }
            } catch (Throwable th) {
                throw th;
            }
        }
        return linkedList;
    }

    public static List<String> getSupportedCameraIds(Context context) {
        ArrayList arrayList = new ArrayList();
        arrayList.addAll(CameraSupport.extractSupportedCameraIds(context));
        return arrayList;
    }

    public static String getVersion() {
        return isLTSBuild() ? My.C(getNativeVersion(), "-lts") : getNativeVersion();
    }

    private static native void ignoreNativeSignal(int i);

    public static void ignoreSignal(Signal signal) {
        ignoreNativeSignal(signal.getValue());
    }

    public static boolean isLTSBuild() {
        return AbiDetect.isNativeLTSBuild();
    }

    /* JADX WARN: Code duplicated, block: B:18:0x0055 A[PHI: r1
      0x0055: PHI (r1v2 com.arthenica.ffmpegkit.LogRedirectionStrategy) = (r1v1 com.arthenica.ffmpegkit.LogRedirectionStrategy), (r1v5 com.arthenica.ffmpegkit.LogRedirectionStrategy) binds: [B:10:0x002d, B:12:0x003a] A[DONT_GENERATE, DONT_INLINE]] */
    private static void log(long j, int i, byte[] bArr) {
        boolean z;
        Level levelFrom = Level.from(i);
        Log log = new Log(j, levelFrom, new String(bArr));
        LogRedirectionStrategy logRedirectionStrategy = globalLogRedirectionStrategy;
        if ((activeLogLevel != Level.AV_LOG_QUIET || i == Level.AV_LOG_STDERR.getValue()) && i <= activeLogLevel.getValue()) {
            Session session = getSession(j);
            boolean z2 = false;
            if (session != null) {
                logRedirectionStrategy = session.getLogRedirectionStrategy();
                session.addLog(log);
                if (session.getLogCallback() != null) {
                    try {
                        session.getLogCallback().apply(log);
                    } catch (Exception e) {
                        new StringBuilder("Exception thrown inside session log callback.").append(AbstractC0659Wh.a(e));
                    }
                    z = true;
                } else {
                    z = false;
                }
            } else {
                z = false;
            }
            LogCallback logCallback = globalLogCallback;
            if (logCallback != null) {
                try {
                    logCallback.apply(log);
                } catch (Exception e2) {
                    new StringBuilder("Exception thrown inside global log callback.").append(AbstractC0659Wh.a(e2));
                }
                z2 = true;
            }
            int i2 = AnonymousClass2.$SwitchMap$com$arthenica$ffmpegkit$LogRedirectionStrategy[logRedirectionStrategy.ordinal()];
            if (i2 != 1) {
                if (i2 != 2) {
                    if (i2 != 3) {
                        if (i2 == 4 && (z2 || z)) {
                            return;
                        }
                    } else if (z) {
                        return;
                    }
                } else if (z2) {
                    return;
                }
                int i3 = AnonymousClass2.$SwitchMap$com$arthenica$ffmpegkit$Level[levelFrom.ordinal()];
            }
        }
    }

    public static native int messagesInTransmit(long j);

    public static native void nativeFFmpegCancel(long j);

    private static native int nativeFFmpegExecute(long j, String[] strArr);

    public static native int nativeFFprobeExecute(long j, String[] strArr);

    public static String[] parseArguments(String str) {
        ArrayList arrayList = new ArrayList();
        StringBuilder sb = new StringBuilder();
        int i = 0;
        boolean z = false;
        boolean z2 = false;
        while (i < str.length()) {
            Character chValueOf = i > 0 ? Character.valueOf(str.charAt(i - 1)) : null;
            char cCharAt = str.charAt(i);
            if (cCharAt == ' ') {
                if (z || z2) {
                    sb.append(cCharAt);
                } else if (sb.length() > 0) {
                    arrayList.add(sb.toString());
                    sb = new StringBuilder();
                }
            } else if (cCharAt != '\'' || (chValueOf != null && chValueOf.charValue() == '\\')) {
                if (cCharAt != '\"' || (chValueOf != null && chValueOf.charValue() == '\\')) {
                    sb.append(cCharAt);
                } else if (z2) {
                    z2 = false;
                } else if (z) {
                    sb.append(cCharAt);
                } else {
                    z2 = true;
                }
            } else if (z) {
                z = false;
            } else if (z2) {
                sb.append(cCharAt);
            } else {
                z = true;
            }
            i++;
        }
        if (sb.length() > 0) {
            arrayList.add(sb.toString());
        }
        return (String[]) arrayList.toArray(new String[0]);
    }

    public static void printToLogcat(int i, String str) {
        do {
            if (str.length() <= 4000) {
                android.util.Log.println(i, TAG, str);
                str = "";
            } else {
                int iLastIndexOf = str.substring(0, 4000).lastIndexOf(10);
                if (iLastIndexOf < 0) {
                    android.util.Log.println(i, TAG, str.substring(0, 4000));
                    str = str.substring(4000);
                } else {
                    android.util.Log.println(i, TAG, str.substring(0, iLastIndexOf));
                    str = str.substring(iLastIndexOf);
                }
            }
        } while (str.length() > 0);
    }

    public static String registerNewFFmpegPipe(Context context) {
        File file = new File(context.getCacheDir(), "pipes");
        if (!file.exists() && !file.mkdirs()) {
            String absolutePath = file.getAbsolutePath();
            StringBuilder sb = new StringBuilder("Failed to create pipes directory: ");
            sb.append(absolutePath);
            sb.append(".");
            return null;
        }
        String str = MessageFormat.format("{0}{1}{2}{3}", file, File.separator, FFMPEG_KIT_NAMED_PIPE_PREFIX, Integer.valueOf(uniqueIdGenerator.getAndIncrement()));
        closeFFmpegPipe(str);
        int iRegisterNewNativeFFmpegPipe = registerNewNativeFFmpegPipe(str);
        if (iRegisterNewNativeFFmpegPipe == 0) {
            return str;
        }
        String.format("Failed to register new FFmpeg pipe %s. Operation failed with rc=%d.", str, Integer.valueOf(iRegisterNewNativeFFmpegPipe));
        return null;
    }

    private static native int registerNewNativeFFmpegPipe(String str);

    private static int safClose(int i) {
        try {
            SparseArray<SAFProtocolUrl> sparseArray = safFileDescriptorMap;
            SAFProtocolUrl sAFProtocolUrl = sparseArray.get(i);
            if (sAFProtocolUrl == null) {
                String.format("SAF fd %d not found.", Integer.valueOf(i));
                return 0;
            }
            ParcelFileDescriptor parcelFileDescriptor = sAFProtocolUrl.getParcelFileDescriptor();
            if (parcelFileDescriptor == null) {
                String.format("ParcelFileDescriptor for SAF fd %d not found.", Integer.valueOf(i));
                return 0;
            }
            sparseArray.delete(i);
            safIdMap.delete(sAFProtocolUrl.getSafId().intValue());
            parcelFileDescriptor.close();
            return 1;
        } catch (Throwable th) {
            String.format("Failed to close SAF fd: %d.%s", Integer.valueOf(i), AbstractC0659Wh.a(th));
            return 0;
        }
    }

    private static int safOpen(int i) {
        try {
            SAFProtocolUrl sAFProtocolUrl = safIdMap.get(i);
            if (sAFProtocolUrl == null) {
                String.format("SAF id %d not found.", Integer.valueOf(i));
                return 0;
            }
            ParcelFileDescriptor parcelFileDescriptorOpenFileDescriptor = sAFProtocolUrl.getContentResolver().openFileDescriptor(sAFProtocolUrl.getUri(), sAFProtocolUrl.getOpenMode());
            sAFProtocolUrl.setParcelFileDescriptor(parcelFileDescriptorOpenFileDescriptor);
            int fd = parcelFileDescriptorOpenFileDescriptor.getFd();
            safFileDescriptorMap.put(fd, sAFProtocolUrl);
            return fd;
        } catch (Throwable th) {
            String.format("Failed to open SAF id: %d.%s", Integer.valueOf(i), AbstractC0659Wh.a(th));
            return 0;
        }
    }

    public static String sessionStateToString(SessionState sessionState) {
        return sessionState.toString();
    }

    public static void setAsyncConcurrencyLimit(int i) {
        if (i > 0) {
            asyncConcurrencyLimit = i;
            ExecutorService executorService = asyncExecutorService;
            asyncExecutorService = Executors.newFixedThreadPool(i);
            executorService.shutdown();
        }
    }

    public static int setEnvironmentVariable(String str, String str2) {
        return setNativeEnvironmentVariable(str, str2);
    }

    public static void setFontDirectory(Context context, String str, Map<String, String> map) {
        setFontDirectoryList(context, Collections.singletonList(str), map);
    }

    public static void setFontDirectoryList(Context context, List<String> list, Map<String, String> map) {
        Object obj;
        File file = new File(context.getCacheDir(), "fontconfig");
        if (!file.exists()) {
            boolean zMkdirs = file.mkdirs();
            StringBuilder sb = new StringBuilder("Created temporary font conf directory: ");
            sb.append(zMkdirs);
            sb.append(".");
        }
        File file2 = new File(file, "fonts.conf");
        if (file2.exists()) {
            boolean zDelete = file2.delete();
            StringBuilder sb2 = new StringBuilder("Deleted old temporary font configuration: ");
            sb2.append(zDelete);
            sb2.append(".");
        }
        StringBuilder sb3 = new StringBuilder("");
        int i = 0;
        if (map != null && map.size() > 0) {
            map.entrySet();
            for (Map.Entry<String, String> entry : map.entrySet()) {
                String key = entry.getKey();
                String value = entry.getValue();
                if (key != null && value != null && key.trim().length() > 0 && value.trim().length() > 0) {
                    sb3.append("    <match target=\"pattern\">\n        <test qual=\"any\" name=\"family\">\n");
                    sb3.append("            <string>" + key + "</string>\n");
                    sb3.append("        </test>\n        <edit name=\"family\" mode=\"assign\" binding=\"same\">\n");
                    sb3.append("            <string>" + value + "</string>\n");
                    sb3.append("        </edit>\n    </match>\n");
                    i++;
                }
            }
        }
        StringBuilder sb4 = new StringBuilder("<?xml version=\"1.0\"?>\n<!DOCTYPE fontconfig SYSTEM \"fonts.dtd\">\n<fontconfig>\n    <dir prefix=\"cwd\">.</dir>\n");
        for (String str : list) {
            sb4.append("    <dir>");
            sb4.append(str);
            sb4.append("</dir>\n");
        }
        sb4.append((CharSequence) sb3);
        sb4.append("</fontconfig>\n");
        AtomicReference atomicReference = new AtomicReference();
        try {
            try {
                try {
                    FileOutputStream fileOutputStream = new FileOutputStream(file2);
                    atomicReference.set(fileOutputStream);
                    fileOutputStream.write(sb4.toString().getBytes());
                    fileOutputStream.flush();
                    String.format("Saved new temporary font configuration with %d font name mappings.", Integer.valueOf(i));
                    setFontconfigConfigurationPath(file.getAbsolutePath());
                    for (String str2 : list) {
                        StringBuilder sb5 = new StringBuilder();
                        sb5.append("Font directory ");
                        sb5.append(str2);
                        sb5.append(" registered successfully.");
                    }
                    if (atomicReference.get() != null) {
                        obj = atomicReference.get();
                        ((FileOutputStream) obj).close();
                    }
                } catch (IOException e) {
                    String string = Arrays.toString(list.toArray());
                    String strA = AbstractC0659Wh.a(e);
                    StringBuilder sb6 = new StringBuilder();
                    sb6.append("Failed to set font directory: ");
                    sb6.append(string);
                    sb6.append(".");
                    sb6.append(strA);
                    if (atomicReference.get() != null) {
                        obj = atomicReference.get();
                    }
                }
            } catch (Throwable th) {
                if (atomicReference.get() != null) {
                    try {
                        ((FileOutputStream) atomicReference.get()).close();
                    } catch (IOException unused) {
                    }
                }
                throw th;
            }
        } catch (IOException unused2) {
        }
    }

    public static int setFontconfigConfigurationPath(String str) {
        return setNativeEnvironmentVariable("FONTCONFIG_PATH", str);
    }

    public static void setLogLevel(Level level) {
        if (level != null) {
            activeLogLevel = level;
            setNativeLogLevel(level.getValue());
        }
    }

    public static void setLogRedirectionStrategy(LogRedirectionStrategy logRedirectionStrategy) {
        globalLogRedirectionStrategy = logRedirectionStrategy;
    }

    private static native int setNativeEnvironmentVariable(String str, String str2);

    private static native void setNativeLogLevel(int i);

    public static void setSessionHistorySize(int i) {
        if (i >= 1000) {
            throw new IllegalArgumentException("Session history size must not exceed the hard limit!");
        }
        if (i > 0) {
            sessionHistorySize = i;
            deleteExpiredSessions();
        }
    }

    private static void statistics(long j, int i, float f, float f2, long j2, double d, double d2, double d3) {
        Statistics statistics = new Statistics(j, i, f, f2, j2, d, d2, d3);
        Session session = getSession(j);
        if (session != null && session.isFFmpeg()) {
            FFmpegSession fFmpegSession = (FFmpegSession) session;
            fFmpegSession.addStatistics(statistics);
            if (fFmpegSession.getStatisticsCallback() != null) {
                try {
                    fFmpegSession.getStatisticsCallback().apply(statistics);
                } catch (Exception e) {
                    new StringBuilder("Exception thrown inside session statistics callback.").append(AbstractC0659Wh.a(e));
                }
            }
        }
        StatisticsCallback statisticsCallback = globalStatisticsCallback;
        if (statisticsCallback != null) {
            try {
                statisticsCallback.apply(statistics);
            } catch (Exception e2) {
                new StringBuilder("Exception thrown inside global statistics callback.").append(AbstractC0659Wh.a(e2));
            }
        }
    }

    public static void asyncFFmpegExecute(FFmpegSession fFmpegSession, ExecutorService executorService) {
        fFmpegSession.setFuture(executorService.submit(new AsyncFFmpegExecuteTask(fFmpegSession)));
    }

    public static void asyncFFprobeExecute(FFprobeSession fFprobeSession, ExecutorService executorService) {
        fFprobeSession.setFuture(executorService.submit(new AsyncFFprobeExecuteTask(fFprobeSession)));
    }

    public static void asyncGetMediaInformationExecute(MediaInformationSession mediaInformationSession, ExecutorService executorService, int i) {
        mediaInformationSession.setFuture(executorService.submit(new AsyncGetMediaInformationTask(mediaInformationSession, Integer.valueOf(i))));
    }
}
