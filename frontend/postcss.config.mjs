import plugin from "tailwindcss/plugin";

module.exports = plugin(({ addUtilities }) => {
  addUtilities({
    ".text-balance": { "text-wrap": "balance" },
  });
});
