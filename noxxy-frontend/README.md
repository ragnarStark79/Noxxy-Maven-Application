# Noxxy Frontend - Modern Notes Management UI

A beautiful, modern web interface for the Noxxy notes management application.

## Features

✨ **Premium Design** - Glassmorphism effects, gradient backgrounds, smooth animations
🔐 **Secure Authentication** - JWT-based login and registration
📝 **Full Note Management** - Create, edit, delete, search notes
📁 **Folder Organization** - Organize notes into custom folders
⭐ **Favorites & Archive** - Quick access to important notes
🗑️ **Smart Trash** - Soft delete with restore capability
⏰ **Reminders** - Set reminders for your notes
🔍 **Real-time Search** - Instant search across all notes
📱 **Responsive Design** - Works on desktop and mobile

## Quick Start

1. **Ensure Backend is Running:**
   ```bash
   cd ../noxxy
   docker-compose up -d
   ```

2. **Start Frontend Server:**
   ```bash
   # Using Python
   python -m http.server 3000
   
   # Or using Node.js
   npx serve -p 3000
   
   # Or using PHP
   php -S localhost:3000
   ```

3. **Open in Browser:**
   ```
   http://localhost:3000
   ```

## Project Structure

```
noxxy-frontend/
├── index.html          # Login/Register page
├── dashboard.html      # Main notes dashboard
├── css/
│   └── styles.css      # Complete design system
├── js/
│   ├── auth.js         # Authentication logic
│   └── dashboard.js    # Dashboard functionality
└── assets/
    └── images/         # Images and icons
```

## Configuration

The frontend connects to the backend API at `http://localhost:8080/api` by default.

To change the API URL, edit `API_BASE_URL` in:
- `js/auth.js`
- `js/dashboard.js`

## Usage

### Creating Notes
1. Click "New Note" button
2. Fill in title and content
3. Optionally assign to a folder
4. Set a reminder if needed
5. Click "Save Note"

### Managing Notes
- Click the ⭐ icon to favorite
- Click the 📦 icon to archive
- Click the 🗑️ icon to move to trash
- Click the ✏️ icon to edit
- Use search bar for instant filtering

### Organizing with Folders
- Create folders from sidebar
- Drag notes between folders
- Click folder name to filter notes
- Delete folders (notes move to root)

### Trash Management
- Access trash from sidebar
- Restore notes with restore button
- Permanently delete from trash
- Notes auto-delete after 30 days

## Technology Stack

- **HTML5** - Semantic markup
- **CSS3** - Modern CSS with variables, gradients, animations
- **Vanilla JavaScript** - No frameworks, pure ES6+
- **RESTful API** - Backend integration

## Browser Support

- Chrome/Edge (latest)
- Firefox (latest)
- Safari (latest)
- Mobile browsers

## Development

### File Organization

**CSS Structure:**
- Design tokens (colors, spacing, etc.)
- Reset & base styles
- Component styles
- Layout styles
- Responsive breakpoints

**JavaScript Structure:**
- API integration
- State management
- DOM manipulation
- Event handlers
- Utility functions

## Features in Detail

### Authentication
- JWT token storage
- Auto-redirect if logged in
- Secure logout
- Form validation
- Error handling

### Dashboard
- Real-time note updates
- Smooth animations
- Responsive grid layout
- Modal dialogs
- Toast notifications

### Search
- Instant client-side search
- Search by title and content
- Debounced input
- Highlighted results

## Customization

### Colors
Edit CSS variables in `css/styles.css`:
```css
:root {
    --primary: #667eea;
    --secondary: #764ba2;
    --accent: #f093fb;
    /* ... */
}
```

### Animations
Adjust transition timings:
```css
:root {
    --transition-fast: 150ms;
    --transition-base: 250ms;
    --transition-slow: 350ms;
}
```

## Production Deployment

1. **Update API URL** in JavaScript files
2. **Enable HTTPS** for secure communication
3. **Minify Assets** for better performance
4. **Configure CDN** for static assets
5. **Set CSP Headers** for security
6. **Enable Caching** for optimal performance

## Security Considerations

- Tokens stored in localStorage (consider httpOnly cookies for production)
- All API calls use HTTPS in production
- Input sanitization before rendering
- CORS configured on backend
- XSS protection via Content Security Policy

## Troubleshooting

**Can't login:**
- Check backend is running at `localhost:8080`
- Verify CORS is enabled on backend
- Check browser console for errors

**Notes not loading:**
- Verify JWT token is valid
- Check API_BASE_URL is correct
- Ensure backend endpoints are accessible

**Styling issues:**
- Clear browser cache
- Check Google Fonts is loading
- Verify CSS file path is correct

## License

MIT License

## Author

Noxxy Development Team

---

**Made with ❤️ using modern web technologies**
