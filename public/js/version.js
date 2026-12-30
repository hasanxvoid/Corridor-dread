// NIGHTMARE: THE FORGOTTEN PLACES — App Version & Monetization Hook Registry
window.NP_VERSION = '9.0.0-scarehouse';

window.GameHooks = {
  onChapterComplete: (missionId, stats) => {
    console.log('[GameHooks.onChapterComplete]', missionId, stats);
    if (window.AndroidAdMob && typeof window.AndroidAdMob.showInterstitial === 'function') {
      window.AndroidAdMob.showInterstitial('chapter_complete');
    }
  },
  onPlayerRevive: (callback) => {
    console.log('[GameHooks.onPlayerRevive] Rewarded Ad requested');
    if (window.AndroidAdMob && typeof window.AndroidAdMob.showRewarded === 'function') {
      window.AndroidAdMob.showRewarded('revive', callback);
    } else if (typeof callback === 'function') {
      callback(true);
    }
  },
  onDeathScreen: (killerId, missionId) => {
    console.log('[GameHooks.onDeathScreen]', killerId, missionId);
    if (window.AndroidAdMob && typeof window.AndroidAdMob.onDeathScreen === 'function') {
      window.AndroidAdMob.onDeathScreen(killerId, missionId);
    }
  }
};
