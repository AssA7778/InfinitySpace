package com.lody.virtual.helper.compat;

import com.lody.virtual.diagnostics.Diagnostics;

import android.annotation.TargetApi;
import android.os.Build;
import android.os.SystemClock;

import com.lody.virtual.helper.utils.Reflect;
import com.lody.virtual.helper.utils.VLog;

import java.io.File;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import mirror.com.android.internal.content.NativeLibraryHelper;
import mirror.dalvik.system.VMRuntime;

public class NativeLibraryHelperCompat {

	private static String TAG = NativeLibraryHelperCompat.class.getSimpleName();

	public static int copyNativeBinaries(File apkFile, File sharedLibraryDir) {
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			return copyNativeBinariesAfterL(apkFile, sharedLibraryDir);
		} else {
			return copyNativeBinariesBeforeL(apkFile, sharedLibraryDir);
		}
	}

	private static int copyNativeBinariesBeforeL(File apkFile, File sharedLibraryDir) {
		try {
			return Reflect.on(NativeLibraryHelper.TYPE).call("copyNativeBinariesIfNeededLI", apkFile, sharedLibraryDir)
					.get();
		} catch (Throwable e) {
			e.printStackTrace();
		}
		return -1;
	}

	@TargetApi(Build.VERSION_CODES.LOLLIPOP)
	private static int copyNativeBinariesAfterL(File apkFile, File sharedLibraryDir) {
		try {
			Set<String> abis = getABIsFromApk(apkFile.getAbsolutePath());
			if (abis == null || abis.isEmpty()) return 0;

			// A 32-bit config split must never overwrite a 64-bit library
			// with the same basename in the shared extraction directory.
			boolean is64 = VMRuntime.is64Bit.call(VMRuntime.getRuntime.call());
			String abi = selectAbi(abis, is64 ? Build.SUPPORTED_64_BIT_ABIS : Build.SUPPORTED_32_BIT_ABIS);
			if (abi == null) {
				Diagnostics.event("native split incompatible with process ABI", null);
				return -1;
			}
			try (java.io.Closeable handle = (java.io.Closeable)
					NativeLibraryHelper.Handle.create.callWithException(apkFile)) {
				if (handle == null) throw new IllegalStateException("Missing APK handle");
				int result = NativeLibraryHelper.copyNativeBinaries.callWithException(handle, sharedLibraryDir, abi);
				if (result < 0) Diagnostics.event("native extraction failed code=" + result, null);
				return result;
			}
		} catch (Throwable e) {
			Diagnostics.event("native extraction error", e);
			return -1;
		}
	}

	static String selectAbi(Set<String> available, String[] supported) {
		for (String abi : supported) {
			if (available.contains(abi)) return abi;
		}
		return null;
	}

	@TargetApi(Build.VERSION_CODES.LOLLIPOP)
	private static boolean isVM64(Set<String> supportedABIs) {
		if (Build.SUPPORTED_64_BIT_ABIS.length == 0) {
			return false;
		}

		if (supportedABIs == null || supportedABIs.isEmpty()) {
			return true;
		}

		for (String supportedAbi : supportedABIs) {
			if ("arm64-v8a".equals(supportedAbi) || "x86_64".equals(supportedAbi) || "mips64".equals(supportedAbi)) {
				return true;
			}
		}

		return false;
	}

	private static Set<String> getABIsFromApk(String apk) {
		// Handle split APK directories: path may be a directory containing base.apk + split APKs
		File apkPath = new File(apk);
		if (apkPath.isDirectory()) {
			Set<String> allABIs = new HashSet<>();
			File[] apkFiles = apkPath.listFiles((dir, name) -> name.endsWith(".apk"));
			if (apkFiles != null) {
				for (File f : apkFiles) {
					Set<String> abis = getABIsFromSingleApk(f.getAbsolutePath());
					if (abis != null) {
						allABIs.addAll(abis);
					}
				}
			}
			return allABIs.isEmpty() ? null : allABIs;
		}
		return getABIsFromSingleApk(apk);
	}

	private static Set<String> getABIsFromSingleApk(String apk) {
		try (ZipFile apkFile = new ZipFile(apk)) {
			Enumeration<? extends ZipEntry> entries = apkFile.entries();
			Set<String> supportedABIs = new HashSet<String>();
			while (entries.hasMoreElements()) {
				ZipEntry entry = entries.nextElement();
				String name = entry.getName();
				if (name.contains("../")) {
					continue;
				}
				if (name.startsWith("lib/") && name.lastIndexOf('/') > 4 && !entry.isDirectory() && name.endsWith(".so")) {
					String supportedAbi = name.substring(name.indexOf("/") + 1, name.lastIndexOf("/"));
					supportedABIs.add(supportedAbi);
				}
			}
			return supportedABIs;
		} catch (Exception e) {
			e.printStackTrace();
		}

		return null;
	}

	public static boolean isApk64(String apk) {
		long start = SystemClock.elapsedRealtime();
		Set<String> abIsFromApk = getABIsFromApk(apk);
		System.out.println("pkg: " + apk + " abis: " + abIsFromApk + " cost: " + (SystemClock.elapsedRealtime() - start));
		return isVM64(abIsFromApk);
	}
}
