config.set({
	browsers: ["ChromeHeadlessAllowingFrequentUrlChanges"],
	customLaunchers: {
		ChromeHeadlessAllowingFrequentUrlChanges: {
			base: "ChromeHeadless",
			flags: ["--disable-ipc-flooding-protection"],
		},
	},
});
