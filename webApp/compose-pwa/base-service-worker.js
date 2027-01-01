importScripts("workbox/workbox-sw.js");

workbox.setConfig({ modulePathPrefix: "workbox/" });

self.skipWaiting();
workbox.core.clientsClaim();
workbox.precaching.cleanupOutdatedCaches();
workbox.precaching.precacheAndRoute(self.__WB_MANIFEST);

self.addEventListener("push", (event) => {
	const { title, body, page, tag } = event.data.json();
	event.waitUntil(
		self.registration.showNotification(title, {
			body,
			tag,
			icon: "icons/icon-192x192.png",
			data: { page },
		}),
	);
});

self.addEventListener("notificationclick", (event) => {
	event.notification.close();
	event.waitUntil(openPage(event.notification.data.page));
});

async function openPage(page) {
	const [openWindow] = await self.clients.matchAll({ type: "window" });
	if (openWindow) {
		openWindow.postMessage({ openedNotificationPage: page });
		await openWindow.focus();
	} else {
		await self.clients.openWindow(new URL(page, self.registration.scope));
	}
}
