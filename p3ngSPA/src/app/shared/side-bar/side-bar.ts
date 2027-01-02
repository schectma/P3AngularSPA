import { Component, inject, input, output, signal } from '@angular/core';
import { Router, RouterLink, RouterLinkActive } from '@angular/router';
import { AuthService } from '../../core/services/auth-service';


// placeholder sidebar component for testing end to end authentication. Not really meant to be used but you're welcome to add to it.
@Component({
    imports: [RouterLink, RouterLinkActive],
    selector: 'app-side-bar',
    styleUrl: './side-bar.css',
    templateUrl: './side-bar.html',
})
export class SideBar {
    private readonly auth = inject(AuthService);
    private readonly router = inject(Router);

    
    protected readonly isLoggedIn = this.auth.isLoggedIn;
    protected readonly displayName = signal(this.auth.currentUser()?.displayname ?? '');
    isCollapsed = input(false);
    toggle = output<void>();
    protected readonly isAdmin = this.auth.isAdmin;

    protected readonly topLinks = [
        { label: 'Home', path: '/home' },
        { label: 'Create Listing', path: '/create-listing' },
        { label: 'View Listings', path: '/listings'},
        { label: 'Favorites', path: '/favorites' },
    ];

    toggleSidebar() {
        this.toggle.emit();
    }


    protected readonly adminLinks = [
        { label: 'Manage Catalog', path: '/catalog'},
    ];

    protected logout(): void {
        this.auth.logout();
        this.auth.clearSession();
        this.router.navigateByUrl('/home');
    }
}